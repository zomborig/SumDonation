package com.sumup.donationbox;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.sumup.merchant.reader.api.SumUpAPI;
import com.sumup.merchant.reader.api.SumUpLogin;
import com.sumup.merchant.reader.api.SumUpPayment;
import com.sumup.merchant.reader.models.Merchant;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Full-screen donation screen: optional header (logo + name), optional "Choose an amount" prompt,
 * three amount buttons and an optional "Other amount" button. Shows a thank-you / failed screen
 * after each payment, warns about low battery or missing internet, dims the screen when idle and
 * keeps the card reader connected.
 */
public class KioskActivity extends BaseActivity {

    private static final int REQUEST_CODE_PAYMENT_KIOSK = 101;
    private static final int REQUEST_CODE_LOGIN_KIOSK = 102;

    // Opened from the settings only to preview the feedback screen: no login, no payment,
    // the kiosk closes again when the feedback closes.
    static final String EXTRA_PREVIEW = "preview";
    static final String PREVIEW_SUCCESS = "success";
    static final String PREVIEW_FAILURE = "failure";

    private static final long FEEDBACK_SUCCESS_MS = 4000L;
    private static final long FEEDBACK_FAILURE_MS = 6000L;
    private static final int LOW_BATTERY_PERCENT = 20;

    private TextView mResultCodeTextView;
    private TextView mResultMessageTextView;
    private TextView mTxCodeTextView;
    private TextView mWarningView;

    private Button mChargeAmount1Button;
    private Button mChargeAmount2Button;
    private Button mChargeAmount3Button;

    private BigDecimal mAmount1;
    private BigDecimal mAmount2;
    private BigDecimal mAmount3;

    // Fallback currency, replaced by the merchant's currency once logged in
    private SumUpPayment.Currency mPaymentCurrency = SumUpPayment.Currency.HUF;

    // True while the SumUp login screen is open, so we do not open it twice
    private boolean mLoginInProgress = false;
    // True after the user cancelled the login, so onResume does not reopen it in a loop.
    // Tapping an amount button asks for the login again.
    private boolean mLoginDeclined = false;

    private boolean mDebugMode = false;
    private String mPreview;

    // Amount of the payment in progress, for the thank-you screen
    private String mLastAmountText = null;

    private View mFeedbackView;
    private TextView mFeedbackIcon;
    private TextView mFeedbackTitle;
    private TextView mFeedbackSubtitle;
    private TextView mFeedbackOtherLanguages;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mHideFeedbackTask = this::hideFeedback;

    // Card reader keep-alive (0 = off) and screen dimming (0 = off), in minutes, from the settings
    private long mReaderKeepAliveMs;
    private long mDimAfterMs;
    private float mDimmedBrightness;
    private long mScreenOffAfterMs;
    private boolean mDimmed = false;
    private boolean mSwallowTouch = false;

    private final Runnable mPrepareReaderTask = new Runnable() {
        @Override
        public void run() {
            prepareCardReader();
            if (mReaderKeepAliveMs > 0) {
                mHandler.postDelayed(this, mReaderKeepAliveMs);
            }
        }
    };
    private final Runnable mDimTask = this::dimScreen;
    // Screen off when idle: stop keeping the screen on, the phone's own timeout switches it off
    private final Runnable mScreenOffTask = () ->
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

    // Warnings
    private boolean mBatteryLow = false;
    private int mBatteryPercent = 100;
    private boolean mOffline = false;
    private ConnectivityManager.NetworkCallback mNetworkCallback;
    private final BroadcastReceiver mBatteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateBattery(intent);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_kiosk);

        // Keep the screen on while the kiosk is shown
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        if (savedInstanceState != null) {
            mLoginInProgress = savedInstanceState.getBoolean("loginInProgress", false);
            mLoginDeclined = savedInstanceState.getBoolean("loginDeclined", false);
        }
        mPreview = getIntent().getStringExtra(EXTRA_PREVIEW);

        SharedPreferences prefs = getSharedPreferences(SettingsActivity.PREFS_NAME, MODE_PRIVATE);
        mDebugMode = prefs.getBoolean(SettingsActivity.KEY_DEBUG_MODE, false);
        mReaderKeepAliveMs = prefs.getInt(SettingsActivity.KEY_READER_KEEPALIVE_MINUTES,
                SettingsActivity.DEFAULT_READER_KEEPALIVE_MINUTES) * 60_000L;
        mDimAfterMs = prefs.getInt(SettingsActivity.KEY_DIM_MINUTES,
                SettingsActivity.DEFAULT_DIM_MINUTES) * 60_000L;
        mDimmedBrightness = prefs.getInt(SettingsActivity.KEY_DIM_BRIGHTNESS,
                SettingsActivity.DEFAULT_DIM_BRIGHTNESS) / 100f;
        mScreenOffAfterMs = prefs.getInt(SettingsActivity.KEY_SCREEN_OFF_MINUTES, 0) * 60_000L;

        // Debug texts at the bottom
        mResultCodeTextView = findViewById(R.id.kiosk_result_code);
        mResultMessageTextView = findViewById(R.id.kiosk_result_message);
        mTxCodeTextView = findViewById(R.id.kiosk_tx_code);
        findViewById(R.id.kiosk_debug_texts).setVisibility(mDebugMode ? View.VISIBLE : View.GONE);

        mWarningView = findViewById(R.id.kiosk_warning);

        // Payment feedback overlay: tap anywhere to close it early
        mFeedbackView = findViewById(R.id.kiosk_feedback);
        mFeedbackIcon = findViewById(R.id.kiosk_feedback_icon);
        mFeedbackTitle = findViewById(R.id.kiosk_feedback_title);
        mFeedbackSubtitle = findViewById(R.id.kiosk_feedback_subtitle);
        mFeedbackOtherLanguages = findViewById(R.id.kiosk_feedback_other_languages);
        mFeedbackView.setOnClickListener(v -> {
            mHandler.removeCallbacks(mHideFeedbackTask);
            hideFeedback();
        });

        setUpHeader(prefs);
        setUpPrompt(prefs);

        loadAmountsFromPreferences(prefs);

        mChargeAmount1Button = findViewById(R.id.button_charge_amount_1);
        mChargeAmount2Button = findViewById(R.id.button_charge_amount_2);
        mChargeAmount3Button = findViewById(R.id.button_charge_amount_3);
        ButtonColors.apply(mChargeAmount1Button, prefs.getString(SettingsActivity.KEY_COLOR_1, ButtonColors.DEFAULT_1));
        ButtonColors.apply(mChargeAmount2Button, prefs.getString(SettingsActivity.KEY_COLOR_2, ButtonColors.DEFAULT_2));
        ButtonColors.apply(mChargeAmount3Button, prefs.getString(SettingsActivity.KEY_COLOR_3, ButtonColors.DEFAULT_3));
        mChargeAmount1Button.setOnClickListener(v -> initiatePayment(mAmount1));
        mChargeAmount2Button.setOnClickListener(v -> initiatePayment(mAmount2));
        mChargeAmount3Button.setOnClickListener(v -> initiatePayment(mAmount3));

        // Optional "Other amount" button: light grey, opens the keypad
        Button otherAmountButton = findViewById(R.id.button_other_amount);
        if (prefs.getBoolean(SettingsActivity.KEY_OTHER_AMOUNT, false)) {
            otherAmountButton.setVisibility(View.VISIBLE);
            ButtonColors.apply(otherAmountButton, prefs.getString(SettingsActivity.KEY_COLOR_OTHER, ButtonColors.DEFAULT_OTHER));
            otherAmountButton.setOnClickListener(v -> OtherAmountDialog.show(this,
                    mPaymentCurrency.name(), this::initiatePayment));
        }

        arrangePaymentButtons();

        // Exit for devices with gesture navigation (no long-pressable Back key):
        // long press on the bottom edge of the screen (the status area).
        findViewById(R.id.kiosk_status_area).setOnLongClickListener(v -> {
            exitKiosk();
            return true;
        });

        updateCurrencyAndButtons();
        setKioskMode(true);

        if (mPreview != null && savedInstanceState == null) {
            // Example amount for the preview: the middle button
            mLastAmountText = AmountFormat.format(this, mAmount2, mPaymentCurrency.name());
            showPaymentFeedback(PREVIEW_SUCCESS.equals(mPreview));
        }
    }

    /**
     * Portrait: the buttons are stacked as wide rows. Landscape: they stand side by side as
     * equal columns (3 or 4), so the width is not wasted. The screen is rebuilt on rotation,
     * so this runs again. The label shrinks automatically if it does not fit.
     */
    private void arrangePaymentButtons() {
        LinearLayout buttons = findViewById(R.id.payment_buttons_layout);
        boolean landscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        buttons.setOrientation(landscape ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);

        int gap = Math.round(8 * getResources().getDisplayMetrics().density);
        int textSize = getSharedPreferences(SettingsActivity.PREFS_NAME, MODE_PRIVATE)
                .getInt(SettingsActivity.KEY_BUTTON_TEXT_SIZE, SettingsActivity.DEFAULT_BUTTON_TEXT_SIZE);
        for (int i = 0; i < buttons.getChildCount(); i++) {
            View child = buttons.getChildAt(i);
            LinearLayout.LayoutParams params = landscape
                    ? new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                    : new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
            if (landscape) {
                params.setMargins(gap / 2, gap, gap / 2, gap);
            } else {
                params.setMargins(0, gap, 0, gap);
            }
            child.setLayoutParams(params);

            if (child instanceof Button) {
                // Size from the settings; shrinks automatically only if the text does not fit
                int maxSp = textSize;
                ((Button) child).setAutoSizeTextTypeUniformWithConfiguration(
                        14, maxSp, 1, TypedValue.COMPLEX_UNIT_SP);
                ((Button) child).setMaxLines(1);
            }
        }
    }

    /** Logo and display name at the top; hidden if switched off or if there is neither. */
    private void setUpHeader(SharedPreferences prefs) {
        View header = findViewById(R.id.kiosk_header);
        if (!prefs.getBoolean(SettingsActivity.KEY_SHOW_HEADER, true)) {
            header.setVisibility(View.GONE);
            return;
        }

        boolean any = false;
        ImageView logoView = findViewById(R.id.kiosk_logo);
        Bitmap logo = Logo.load(this);
        if (logo != null) {
            logoView.setImageBitmap(logo);
            logoView.setVisibility(View.VISIBLE);
            any = true;
        }

        TextView titleView = findViewById(R.id.kiosk_title);
        String displayName = AccountStatus.displayName(this);
        if (!displayName.isEmpty()) {
            titleView.setText(displayName);
            titleView.setVisibility(View.VISIBLE);
            any = true;
        }
        if (logo == null) {
            titleView.setPaddingRelative(0, 0, 0, 0);
            ((android.view.ViewGroup.MarginLayoutParams) titleView.getLayoutParams()).setMarginStart(0);
        }
        header.setVisibility(any ? View.VISIBLE : View.GONE);
    }

    /** "Choose an amount" in the main language, and smaller in the additional languages. */
    private void setUpPrompt(SharedPreferences prefs) {
        View prompt = findViewById(R.id.kiosk_prompt);
        if (!prefs.getBoolean(SettingsActivity.KEY_SHOW_PROMPT, true)) {
            prompt.setVisibility(View.GONE);
            return;
        }
        prompt.setVisibility(View.VISIBLE);
        TextView other = findViewById(R.id.kiosk_prompt_other);
        String others = Languages.inAdditionalLanguages(this, R.string.kiosk_choose_amount);
        other.setText(others);
        other.setVisibility(others.isEmpty() ? View.GONE : View.VISIBLE);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean("loginInProgress", mLoginInProgress);
        outState.putBoolean("loginDeclined", mLoginDeclined);
    }

    private void loadAmountsFromPreferences(SharedPreferences prefs) {
        mAmount1 = new BigDecimal(prefs.getString(SettingsActivity.KEY_AMOUNT_1, SettingsActivity.DEFAULT_AMOUNT_1));
        mAmount2 = new BigDecimal(prefs.getString(SettingsActivity.KEY_AMOUNT_2, SettingsActivity.DEFAULT_AMOUNT_2));
        mAmount3 = new BigDecimal(prefs.getString(SettingsActivity.KEY_AMOUNT_3, SettingsActivity.DEFAULT_AMOUNT_3));
    }

    /**
     * Reads the currency of the logged-in merchant (if any) and refreshes the button labels.
     * Called on every resume, so a login made after the kiosk opened is picked up.
     */
    private void updateCurrencyAndButtons() {
        if (SumUpAPI.isLoggedIn()) {
            Merchant merchant = SumUpAPI.getCurrentMerchant();
            if (merchant != null && merchant.getCurrency() != null) {
                mPaymentCurrency = merchant.getCurrency();
            }
        }

        String currency = mPaymentCurrency.name();
        mChargeAmount1Button.setText(AmountFormat.format(this, mAmount1, currency));
        mChargeAmount2Button.setText(AmountFormat.format(this, mAmount2, currency));
        mChargeAmount3Button.setText(AmountFormat.format(this, mAmount3, currency));
    }

    /**
     * Opens the SumUp login screen with the affiliate key saved in the settings.
     */
    private void requestLogin() {
        if (mLoginInProgress) {
            return;
        }

        SharedPreferences prefs = getSharedPreferences(SettingsActivity.PREFS_NAME, MODE_PRIVATE);
        String affiliateKey = prefs.getString(SettingsActivity.KEY_AFFILIATE_ID, "").trim();

        if (affiliateKey.isEmpty()) {
            showMessage(getString(R.string.affiliate_id_not_set));
            return;
        }

        mLoginInProgress = true;
        SumUpLogin sumupLogin = SumUpLogin.builder(affiliateKey).build();
        SumUpAPI.openLoginActivity(this, sumupLogin, REQUEST_CODE_LOGIN_KIOSK);
    }

    private void initiatePayment(BigDecimal amount) {
        if (!SumUpAPI.isLoggedIn()) {
            // The session has expired or the user logged out: ask for the login right here
            mLoginDeclined = false;
            requestLogin();
            return;
        }

        updateCurrencyAndButtons();
        mLastAmountText = AmountFormat.format(this, amount, mPaymentCurrency.name());

        SumUpPayment payment = SumUpPayment.builder()
                .total(amount)
                .currency(mPaymentCurrency)
                .title("Perselypénz (SumUp)")
                .foreignTransactionId(UUID.randomUUID().toString()) // Must be unique
                .configureRetryPolicy(2000, 60000, true)
                .skipSuccessScreen() // our own thank-you screen is shown instead
                .build();

        SumUpAPI.checkout(KioskActivity.this, payment, REQUEST_CODE_PAYMENT_KIOSK);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_CODE_LOGIN_KIOSK) {
            mLoginInProgress = false;
            resetResultViews();
            if (SumUpAPI.isLoggedIn()) {
                mLoginDeclined = false;
                updateCurrencyAndButtons();
            } else {
                mLoginDeclined = true;
                showMessage(getString(R.string.kiosk_tap_to_login));
            }
            return;
        }

        if (requestCode == REQUEST_CODE_PAYMENT_KIOSK) {
            resetResultViews();
            Bundle extras = data != null ? data.getExtras() : null;

            if (extras != null) {
                int sumUpResult = extras.getInt(SumUpAPI.Response.RESULT_CODE);
                mResultCodeTextView.setText(String.format("%s %s", getText(R.string.result_code), sumUpResult));
                mResultMessageTextView.setText(String.format("%s %s", getText(R.string.message), extras.getString(SumUpAPI.Response.MESSAGE)));

                String txCode = extras.getString(SumUpAPI.Response.TX_CODE);
                mTxCodeTextView.setText(String.format("%s %s", getText(R.string.transaction_code),
                        txCode == null ? getText(R.string.not_available) : txCode));

                if (sumUpResult == SumUpAPI.Response.ResultCode.SUCCESSFUL) {
                    showPaymentFeedback(true);
                } else if (sumUpResult == SumUpAPI.Response.ResultCode.ERROR_NOT_LOGGED_IN
                        || sumUpResult == SumUpAPI.Response.ResultCode.ERROR_INVALID_TOKEN) {
                    // The session expired on the server side: log in again
                    mLoginDeclined = false;
                    requestLogin();
                } else {
                    showPaymentFeedback(false);
                }
            } else {
                mResultMessageTextView.setText(String.format("%s %s", getText(R.string.message), getText(R.string.payment_no_data)));
                mResultCodeTextView.setText(String.format("%s %d", getText(R.string.result_code), resultCode));
                showPaymentFeedback(false);
            }
        }
    }

    private void showMessage(String message) {
        mResultMessageTextView.setText(String.format("%s %s", getText(R.string.message), message));
        if (!mDebugMode) {
            // The result texts are hidden outside debug mode: show the message as a toast
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Full-screen feedback for the donor: green tick and thank you, or red cross on failure,
     * in the main language with the additional languages below. Closes by itself or on tap.
     */
    private void showPaymentFeedback(boolean success) {
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(success ? 0xFF43A047 : 0xFFE53935);
        mFeedbackIcon.setBackground(circle);
        mFeedbackIcon.setText(success ? "✓" : "✕");

        int titleRes = success ? R.string.payment_success_title : R.string.payment_failed_title;
        mFeedbackTitle.setText(titleRes);
        String others = Languages.inAdditionalLanguages(this, titleRes);
        mFeedbackOtherLanguages.setText(others);
        mFeedbackOtherLanguages.setVisibility(others.isEmpty() ? View.GONE : View.VISIBLE);

        if (success) {
            mFeedbackSubtitle.setText(mLastAmountText == null ? ""
                    : getString(R.string.payment_success_subtitle, mLastAmountText));
        } else {
            mFeedbackSubtitle.setText(R.string.payment_failed_subtitle);
        }

        mFeedbackView.setVisibility(View.VISIBLE);
        mHandler.removeCallbacks(mHideFeedbackTask);
        mHandler.postDelayed(mHideFeedbackTask, success ? FEEDBACK_SUCCESS_MS : FEEDBACK_FAILURE_MS);
    }

    private void hideFeedback() {
        mFeedbackView.setVisibility(View.GONE);
        if (mPreview != null) {
            finish(); // preview from the settings: go back there
        }
    }

    private void resetResultViews() {
        mResultCodeTextView.setText(getText(R.string.result_code));
        mResultMessageTextView.setText(getText(R.string.message));
        mTxCodeTextView.setText(getText(R.string.transaction_code));
    }

    // ---------------------------------------------------------------------------------------
    // Warnings: low battery (not charging) and no internet

    private void updateBattery(Intent intent) {
        if (intent == null) {
            return;
        }
        int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
        if (level < 0 || scale <= 0) {
            return;
        }
        mBatteryPercent = Math.round(level * 100f / scale);
        mBatteryLow = mBatteryPercent <= LOW_BATTERY_PERCENT && plugged == 0;
        updateWarning();
    }

    private void startNetworkMonitoring() {
        ConnectivityManager connectivity = getSystemService(ConnectivityManager.class);
        if (connectivity == null) {
            return;
        }
        mOffline = !hasInternet(connectivity, connectivity.getActiveNetwork());
        updateWarning();

        mNetworkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(Network network) {
                runOnUiThread(() -> {
                    mOffline = false;
                    updateWarning();
                });
            }

            @Override
            public void onLost(Network network) {
                runOnUiThread(() -> {
                    mOffline = !hasInternet(connectivity, connectivity.getActiveNetwork());
                    updateWarning();
                });
            }
        };
        connectivity.registerDefaultNetworkCallback(mNetworkCallback);
    }

    private static boolean hasInternet(ConnectivityManager connectivity, Network network) {
        if (network == null) {
            return false;
        }
        NetworkCapabilities caps = connectivity.getNetworkCapabilities(network);
        return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    private void stopNetworkMonitoring() {
        if (mNetworkCallback != null) {
            ConnectivityManager connectivity = getSystemService(ConnectivityManager.class);
            if (connectivity != null) {
                try {
                    connectivity.unregisterNetworkCallback(mNetworkCallback);
                } catch (IllegalArgumentException ignored) {
                    // already unregistered
                }
            }
            mNetworkCallback = null;
        }
    }

    private void updateWarning() {
        StringBuilder sb = new StringBuilder();
        if (mOffline) {
            sb.append(getString(R.string.warning_offline));
        }
        if (mBatteryLow) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(getString(R.string.warning_battery_low, mBatteryPercent));
        }
        mWarningView.setText(sb);
        mWarningView.setVisibility(sb.length() > 0 ? View.VISIBLE : View.GONE);
    }

    // ---------------------------------------------------------------------------------------
    // Dimming when idle: the screen stays on but gets faint; the first touch only wakes it up

    private void restartDimTimer() {
        mHandler.removeCallbacks(mDimTask);
        if (mDimAfterMs > 0 && mPreview == null) {
            mHandler.postDelayed(mDimTask, mDimAfterMs);
        }
        // Activity again: keep the screen on and restart the screen-off countdown
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        mHandler.removeCallbacks(mScreenOffTask);
        if (mScreenOffAfterMs > 0 && mPreview == null) {
            mHandler.postDelayed(mScreenOffTask, mScreenOffAfterMs);
        }
    }

    private void dimScreen() {
        mDimmed = true;
        setBrightness(mDimmedBrightness);
    }

    private void undimScreen() {
        mDimmed = false;
        setBrightness(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE);
        // Someone is at the phone: make sure the card reader is connected
        mHandler.post(this::prepareCardReader);
    }

    private void setBrightness(float brightness) {
        WindowManager.LayoutParams params = getWindow().getAttributes();
        params.screenBrightness = brightness;
        getWindow().setAttributes(params);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN && mDimmed) {
            // The first touch only brightens the screen, so it cannot start a payment by accident
            undimScreen();
            mSwallowTouch = true;
        }
        if (mSwallowTouch) {
            if (event.getActionMasked() == MotionEvent.ACTION_UP
                    || event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                mSwallowTouch = false;
                restartDimTimer();
            }
            return true;
        }
        restartDimTimer();
        return super.dispatchTouchEvent(event);
    }

    // ---------------------------------------------------------------------------------------
    // Kiosk mode and exit

    /**
     * Basic Kiosk Mode implementation.
     * For a true kiosk mode, you might need device owner permissions and more robust handling.
     */
    private void setKioskMode(boolean enabled) {
        View decorView = getWindow().getDecorView();
        if (enabled) {
            decorView.setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_FULLSCREEN);
        } else {
            decorView.setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        }
    }

    private void exitKiosk() {
        setKioskMode(false);
        finish();
    }

    // A short press on Back does nothing; only a long press leaves the kiosk.
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            event.startTracking(); // needed to receive onKeyLongPress
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onKeyLongPress(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            exitKiosk();
            return true;
        }
        return super.onKeyLongPress(keyCode, event);
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            return true; // swallow the short press
        }
        return super.onKeyUp(keyCode, event);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        // Back gesture (gesture navigation) - ignored in kiosk mode.
        Toast.makeText(this, getString(R.string.kiosk_exit_hint), Toast.LENGTH_SHORT).show();
    }

    // ---------------------------------------------------------------------------------------
    // Lifecycle

    @Override
    protected void onStart() {
        super.onStart();
        // Coming back to the kiosk (e.g. screen switched on again): ask for the login again
        // even if it was cancelled earlier. A cancel on the login screen that just closed is
        // delivered after this in onActivityResult, so it is not reopened in a loop.
        mLoginDeclined = false;
    }

    @Override
    protected void onResume() {
        super.onResume();
        setKioskMode(true);
        updateCurrencyAndButtons();

        // Warnings: battery (sticky broadcast gives the current state at once) and network
        updateBattery(registerReceiver(mBatteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED)));
        startNetworkMonitoring();

        if (mDimmed) {
            undimScreen();
        }
        restartDimTimer();

        if (mPreview != null) {
            return; // preview only: no login prompt, no card reader
        }

        // The SumUp session may have expired while the device was idle (e.g. a week between uses)
        if (!SumUpAPI.isLoggedIn() && !mLoginDeclined) {
            requestLogin();
        }

        // Connect the card reader now, and again periodically if the keep-alive is switched on
        mHandler.removeCallbacks(mPrepareReaderTask);
        mHandler.post(mPrepareReaderTask);
    }

    @Override
    protected void onPause() {
        super.onPause();
        mHandler.removeCallbacks(mPrepareReaderTask);
        mHandler.removeCallbacks(mDimTask);
        mHandler.removeCallbacks(mScreenOffTask);
        try {
            unregisterReceiver(mBatteryReceiver);
        } catch (IllegalArgumentException ignored) {
            // not registered
        }
        stopNetworkMonitoring();
    }

    /**
     * Connects the card reader ahead of a payment, so it is ready when a donor taps an amount.
     * Only possible when logged in and a card reader has been set up before.
     */
    private void prepareCardReader() {
        if (mPreview == null && SumUpAPI.isLoggedIn()) {
            try {
                SumUpAPI.prepareForCheckout();
            } catch (RuntimeException e) {
                // No reader set up yet or reader not reachable: the checkout will handle it
            }
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            setKioskMode(true);
        }
    }
}
