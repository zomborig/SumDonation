package com.sumup.donationbox; // Use your actual package name

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.sumup.merchant.reader.api.SumUpAPI;
import com.sumup.merchant.reader.api.SumUpLogin;
import com.sumup.merchant.reader.api.SumUpPayment;
import com.sumup.merchant.reader.models.Merchant;

import java.math.BigDecimal;
import java.util.UUID;

public class KioskActivity extends BaseActivity {

    private static final int REQUEST_CODE_PAYMENT_KIOSK = 101; // Unique request code
    private static final int REQUEST_CODE_LOGIN_KIOSK = 102;

    private TextView mResultCodeTextView;
    private TextView mResultMessageTextView;
    private TextView mTxCodeTextView;

    private Button mChargeAmount1Button;
    private Button mChargeAmount2Button;
    private Button mChargeAmount3Button;

    // Define your amounts here
    private BigDecimal AMOUNT_1;
    private BigDecimal AMOUNT_2;
    private BigDecimal AMOUNT_3;

    // Fallback currency, replaced by the merchant's currency once logged in
    private SumUpPayment.Currency mPaymentCurrency = SumUpPayment.Currency.HUF;

    // True while the SumUp login screen is open, so we do not open it twice
    private boolean mLoginInProgress = false;
    // True after the user cancelled the login, so onResume does not reopen it in a loop.
    // Tapping an amount button asks for the login again.
    private boolean mLoginDeclined = false;

    // Debug mode (settings): show result code, message and transaction code at the bottom
    private boolean mDebugMode = false;

    // Amount of the payment in progress, for the thank-you screen
    private String mLastAmountText = null;

    private View mFeedbackView;
    private TextView mFeedbackIcon;
    private TextView mFeedbackTitle;
    private TextView mFeedbackSubtitle;
    private TextView mFeedbackOtherLanguages;

    private static final long FEEDBACK_SUCCESS_MS = 4000L;
    private static final long FEEDBACK_FAILURE_MS = 6000L;
    private final Runnable mHideFeedbackTask = this::hideFeedback;

    // Opened from the settings only to preview the feedback screen: no login, no payment,
    // the kiosk closes again when the feedback closes.
    static final String EXTRA_PREVIEW = "preview";
    static final String PREVIEW_SUCCESS = "success";
    static final String PREVIEW_FAILURE = "failure";
    private String mPreview;

    // How often the card reader connection is refreshed while the kiosk is on screen
    private static final long PREPARE_READER_INTERVAL_MS = 5 * 60 * 1000L;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mPrepareReaderTask = new Runnable() {
        @Override
        public void run() {
            prepareCardReader();
            mHandler.postDelayed(this, PREPARE_READER_INTERVAL_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_kiosk); // Ensure you have activity_kiosk.xml in your layout folder

        // Keep the screen on while the kiosk is shown
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        if (savedInstanceState != null) {
            mLoginInProgress = savedInstanceState.getBoolean("loginInProgress", false);
            mLoginDeclined = savedInstanceState.getBoolean("loginDeclined", false);
        }

        // Initialize TextViews to display results
        mResultCodeTextView = findViewById(R.id.kiosk_result_code);
        mResultMessageTextView = findViewById(R.id.kiosk_result_message);
        mTxCodeTextView = findViewById(R.id.kiosk_tx_code);

        SharedPreferences prefs = getSharedPreferences(SettingsActivity.PREFS_NAME, MODE_PRIVATE);
        mDebugMode = prefs.getBoolean(SettingsActivity.KEY_DEBUG_MODE, false);
        findViewById(R.id.kiosk_debug_texts).setVisibility(mDebugMode ? View.VISIBLE : View.GONE);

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

        // Show the display name from the settings as a header, if set
        TextView titleTextView = findViewById(R.id.kiosk_title);
        String displayName = AccountStatus.displayName(this);
        if (!displayName.isEmpty()) {
            titleTextView.setText(displayName);
            titleTextView.setVisibility(View.VISIBLE);
        }

        // Load amounts from SharedPreferences
        loadAmountsFromPreferences();

        // Setup buttons
        mChargeAmount1Button = findViewById(R.id.button_charge_amount_1);
        mChargeAmount2Button = findViewById(R.id.button_charge_amount_2);
        mChargeAmount3Button = findViewById(R.id.button_charge_amount_3);

        // Button colours from the settings
        ButtonColors.apply(mChargeAmount1Button, prefs.getString(SettingsActivity.KEY_COLOR_1, ButtonColors.DEFAULT_1));
        ButtonColors.apply(mChargeAmount2Button, prefs.getString(SettingsActivity.KEY_COLOR_2, ButtonColors.DEFAULT_2));
        ButtonColors.apply(mChargeAmount3Button, prefs.getString(SettingsActivity.KEY_COLOR_3, ButtonColors.DEFAULT_3));

        mChargeAmount1Button.setOnClickListener(v -> initiatePayment(AMOUNT_1));
        mChargeAmount2Button.setOnClickListener(v -> initiatePayment(AMOUNT_2));
        mChargeAmount3Button.setOnClickListener(v -> initiatePayment(AMOUNT_3));

        // Exit for devices with gesture navigation (no long-pressable Back key):
        // long press on the bottom edge of the screen (the status area).
        View statusArea = findViewById(R.id.kiosk_status_area);
        statusArea.setOnLongClickListener(v -> {
            exitKiosk();
            return true;
        });

        updateCurrencyAndButtons();

        // Attempt to set Kiosk Mode
        setKioskMode(true);

        mPreview = getIntent().getStringExtra(EXTRA_PREVIEW);
        if (mPreview != null && savedInstanceState == null) {
            // Example amount for the preview: the middle button
            mLastAmountText = AMOUNT_2.toPlainString() + " " + mPaymentCurrency.name();
            showPaymentFeedback(PREVIEW_SUCCESS.equals(mPreview));
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean("loginInProgress", mLoginInProgress);
        outState.putBoolean("loginDeclined", mLoginDeclined);
    }

    private void loadAmountsFromPreferences() {
        SharedPreferences prefs = getSharedPreferences(SettingsActivity.PREFS_NAME, MODE_PRIVATE);

        // Load values with defaults if not present
        String amount1Str = prefs.getString(SettingsActivity.KEY_AMOUNT_1, SettingsActivity.DEFAULT_AMOUNT_1);
        String amount2Str = prefs.getString(SettingsActivity.KEY_AMOUNT_2, SettingsActivity.DEFAULT_AMOUNT_2);
        String amount3Str = prefs.getString(SettingsActivity.KEY_AMOUNT_3, SettingsActivity.DEFAULT_AMOUNT_3);

        // Convert to BigDecimal
        AMOUNT_1 = new BigDecimal(amount1Str);
        AMOUNT_2 = new BigDecimal(amount2Str);
        AMOUNT_3 = new BigDecimal(amount3Str);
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

        mChargeAmount1Button.setText(AMOUNT_1.toPlainString() + " " + mPaymentCurrency.name());
        mChargeAmount2Button.setText(AMOUNT_2.toPlainString() + " " + mPaymentCurrency.name());
        mChargeAmount3Button.setText(AMOUNT_3.toPlainString() + " " + mPaymentCurrency.name());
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
            Toast.makeText(this, getString(R.string.affiliate_id_not_set), Toast.LENGTH_LONG).show();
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

        mLastAmountText = amount.toPlainString() + " " + mPaymentCurrency.name();
        updateCurrencyAndButtons();

        SumUpPayment payment = SumUpPayment.builder()
                .total(amount)
                .currency(mPaymentCurrency)
                .title("Perselypénz (SumUp)") // Optional: Add a title
                .foreignTransactionId(UUID.randomUUID().toString()) // Must be unique
                .configureRetryPolicy(2000, 60000, true)
                .skipSuccessScreen() // Optional: Skip the success screen in the SumUp app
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
     * Full-screen feedback for the donor: green tick and thank you, or red cross on failure.
     * Closes by itself after a few seconds or on tap.
     */
    private void showPaymentFeedback(boolean success) {
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(success ? 0xFF43A047 : 0xFFE53935);
        mFeedbackIcon.setBackground(circle);
        mFeedbackIcon.setText(success ? "\u2713" : "\u2715");

        // Large first line in the main language (the app's language),
        // the same text in the additional languages below it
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

    /**
     * Basic Kiosk Mode implementation.
     * For a true kiosk mode, you might need device owner permissions and more robust handling.
     */
    private void setKioskMode(boolean enabled) {
        View decorView = getWindow().getDecorView();
        if (enabled) {
            decorView.setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            // Set the content to appear under the system bars so that the
                            // content doesn't resize when the system bars hide and show.
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            // Hide the nav bar and status bar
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
        // Use a long press on the status area at the bottom to exit.
        Toast.makeText(this, getString(R.string.kiosk_exit_hint), Toast.LENGTH_SHORT).show();
    }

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
        // Re-apply kiosk mode in case it was lost
        setKioskMode(true);

        // Pick up merchant currency (login may have happened meanwhile)
        updateCurrencyAndButtons();

        if (mPreview != null) {
            return; // preview only: no login prompt, no card reader
        }

        // The SumUp session may have expired while the device was idle (e.g. a week between uses)
        if (!SumUpAPI.isLoggedIn() && !mLoginDeclined) {
            requestLogin();
        }

        // Wake up / connect the card reader now and then periodically while the kiosk is shown
        mHandler.removeCallbacks(mPrepareReaderTask);
        mHandler.post(mPrepareReaderTask);
    }

    @Override
    protected void onPause() {
        super.onPause();
        mHandler.removeCallbacks(mPrepareReaderTask);
    }

    /**
     * Connects the card reader ahead of a payment, so it is ready when a donor taps an amount.
     * Only possible when logged in and a card reader has been set up before.
     */
    private void prepareCardReader() {
        if (SumUpAPI.isLoggedIn()) {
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
