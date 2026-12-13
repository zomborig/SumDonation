package com.sumup.donationbox;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.SwitchCompat;

import com.sumup.merchant.reader.api.SumUpAPI;
import com.sumup.merchant.reader.api.SumUpLogin;

/**
 * Settings, in sections: SumUp account, card reader, donation amounts, kiosk mode.
 * Login/logout, the card reader page and the switches act immediately;
 * the Save button stores the display name, the affiliate key, the amounts and the button colours.
 */
public class SettingsActivity extends BaseActivity {

    private static final int REQUEST_CODE_LOGIN = 1;
    private static final int REQUEST_CODE_CARD_READER_PAGE = 4;

    private EditText editAmount1;
    private EditText editAmount2;
    private EditText editAmount3;
    private EditText editAffiliateKey;
    private EditText editDisplayName;
    private TextView textAccountStatus;
    private Button loginLogoutButton;
    private Button[] colorButtons;
    // Chosen button colours (not yet saved until the Save button is pressed)
    private int[] colors = new int[4]; // amounts 1-3 and "Other amount"
    private static final String STATE_COLORS = "colors";

    // Constants for SharedPreferences
    public static final String PREFS_NAME = "DonationBoxPrefs";
    public static final String KEY_AMOUNT_1 = "amount_1";
    public static final String KEY_AMOUNT_2 = "amount_2";
    public static final String KEY_AMOUNT_3 = "amount_3";
    public static final String KEY_AUTO_START_KIOSK = "auto_start_kiosk";
    public static final String KEY_DEBUG_MODE = "debug_mode";
    public static final String KEY_THANKS_LANGUAGES = "thanks_languages";
    public static final String KEY_APP_LANGUAGE = "app_language";
    public static final String KEY_SHOW_HEADER = "show_header";
    public static final String KEY_SHOW_PROMPT = "show_prompt";
    public static final String KEY_OTHER_AMOUNT = "other_amount";
    public static final String KEY_DIM_MINUTES = "dim_minutes";
    public static final String KEY_READER_KEEPALIVE_MINUTES = "reader_keepalive_minutes";
    public static final String KEY_PROTECTION = "protection";
    public static final String KEY_PIN_HASH = "pin_hash";
    public static final String KEY_PIN_SALT = "pin_salt";

    public static final String KEY_DIM_BRIGHTNESS = "dim_brightness";
    public static final String KEY_SCREEN_OFF_MINUTES = "screen_off_minutes";

    public static final int DEFAULT_DIM_MINUTES = 10;
    public static final int DEFAULT_DIM_BRIGHTNESS = 10; // percent
    public static final String KEY_BUTTON_TEXT_SIZE = "button_text_size";
    public static final int DEFAULT_BUTTON_TEXT_SIZE = 40; // sp
    private static final int MIN_BUTTON_TEXT_SIZE = 20; // slider: 20-100 sp
    private static final int SCREEN_OFF_STEP_MINUTES = 15;
    public static final int DEFAULT_READER_KEEPALIVE_MINUTES = 5;
    private static final int REQUEST_CODE_PICK_LOGO = 301;
    public static final String KEY_COLOR_1 = "color_1";
    public static final String KEY_COLOR_2 = "color_2";
    public static final String KEY_COLOR_3 = "color_3";
    public static final String KEY_COLOR_OTHER = "color_other";

    public static final String KEY_AFFILIATE_ID = "affiliate_id";
    public static final String KEY_DISPLAY_NAME = "display_name";

    // Default values
    public static final String DEFAULT_AMOUNT_1 = "500";
    public static final String DEFAULT_AMOUNT_2 = "1000";
    public static final String DEFAULT_AMOUNT_3 = "3000";

    private String currentAffiliateKey;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        // Initialize UI elements
        editAmount1 = findViewById(R.id.edit_amount_1);
        editAmount2 = findViewById(R.id.edit_amount_2);
        editAmount3 = findViewById(R.id.edit_amount_3);
        editAffiliateKey = findViewById(R.id.editAffiliateKey);
        editDisplayName = findViewById(R.id.edit_display_name);
        textAccountStatus = findViewById(R.id.text_account_status);
        loginLogoutButton = findViewById(R.id.button_login_logout);
        Button cardReaderButton = findViewById(R.id.button_card_reader_page);
        SwitchCompat autoStartSwitch = findViewById(R.id.switch_auto_start_kiosk);
        SwitchCompat debugSwitch = findViewById(R.id.switch_debug_mode);
        colorButtons = new Button[]{
                findViewById(R.id.button_color_1),
                findViewById(R.id.button_color_2),
                findViewById(R.id.button_color_3),
                findViewById(R.id.button_color_other)};
        EditText[] amountFields = {editAmount1, editAmount2, editAmount3};

        // Load current values from SharedPreferences (only on first creation,
        // so a rotation keeps what the user typed)
        if (savedInstanceState == null) {
            loadSavedValues();
        } else {
            currentAffiliateKey = getPrefs().getString(KEY_AFFILIATE_ID, "");
            int[] saved = savedInstanceState.getIntArray(STATE_COLORS);
            if (saved != null && saved.length == colors.length) {
                colors = saved;
            } else {
                loadSavedColors();
            }
        }

        // Colour swatches: tap to open the colour picker; the chosen colour is saved at once
        String[] colorKeys = {KEY_COLOR_1, KEY_COLOR_2, KEY_COLOR_3, KEY_COLOR_OTHER};
        for (int i = 0; i < colorButtons.length; i++) {
            final int index = i;
            ButtonColors.apply(colorButtons[i], colors[i]);
            colorButtons[i].setOnClickListener(v -> ColorPickerDialog.show(this, colors[index],
                    index < amountFields.length ? amountFields[index].getText().toString().trim()
                            : getString(R.string.other_amount),
                    color -> {
                        colors[index] = color;
                        ButtonColors.apply(colorButtons[index], color);
                        getPrefs().edit().putString(colorKeys[index], ButtonColors.toStored(color)).apply();
                    }));
        }

        // Amounts: saved while typing, as long as the value is a valid positive number
        String[] amountKeys = {KEY_AMOUNT_1, KEY_AMOUNT_2, KEY_AMOUNT_3};
        for (int i = 0; i < amountFields.length; i++) {
            final int index = i;
            amountFields[i].addTextChangedListener(new SimpleTextWatcher(text -> {
                String value = text.trim();
                if (validateInputNumber(value)) {
                    amountFields[index].setError(null);
                    getPrefs().edit().putString(amountKeys[index], value).apply();
                } else {
                    amountFields[index].setError(getText(R.string.invalid_amount_input));
                }
            }));
        }

        // Display name: saved while typing
        editDisplayName.addTextChangedListener(new SimpleTextWatcher(text -> {
            getPrefs().edit().putString(KEY_DISPLAY_NAME, text.trim()).apply();
            updateAccountSection();
        }));

        // Affiliate key: saved when the field is left (a changed key logs out, so not per letter)
        editAffiliateKey.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                commitAffiliateKey();
            }
        });

        autoStartSwitch.setChecked(getPrefs().getBoolean(KEY_AUTO_START_KIOSK, false));
        autoStartSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                getPrefs().edit().putBoolean(KEY_AUTO_START_KIOSK, isChecked).apply());

        // Main language: the phone's language or one of the app's languages. Saved immediately,
        // the screen is rebuilt in the new language (other screens follow when they come back).
        String[] mainChoices = new String[Languages.NAMES.length + 1];
        mainChoices[0] = getString(R.string.language_system);
        System.arraycopy(Languages.NAMES, 0, mainChoices, 1, Languages.NAMES.length);
        Spinner languageSpinner = findViewById(R.id.spinner_app_language);
        ArrayAdapter<String> languageAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, mainChoices);
        languageAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        languageSpinner.setAdapter(languageAdapter);
        languageSpinner.setSelection(Languages.indexOf(Languages.chosenMain(this)) + 1, false);
        languageSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String code = position == 0 ? "" : Languages.CODES[position - 1];
                if (!code.equals(Languages.chosenMain(SettingsActivity.this))) {
                    getPrefs().edit().putString(KEY_APP_LANGUAGE, code).apply(); // in memory at once, recreate() sees it
                    recreate();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        // Additional languages of the thank-you / failed screens: multi-choice dialog, saved immediately
        Button thanksLanguagesButton = findViewById(R.id.button_thanks_languages);
        thanksLanguagesButton.setText(Languages.additionalSummary(this));
        thanksLanguagesButton.setOnClickListener(v -> {
            boolean[] checked = Languages.additionalCheckedArray(this);
            new AlertDialog.Builder(this)
                    .setTitle(R.string.thanks_languages)
                    .setMultiChoiceItems(Languages.NAMES, checked,
                            (dialog, which, isChecked) -> checked[which] = isChecked)
                    .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                        Languages.saveAdditional(this, checked);
                        thanksLanguagesButton.setText(Languages.additionalSummary(this));
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
        });

        setUpKioskOptions();
        setUpSecurity();

        // Preview the kiosk feedback screens without a payment (uses the saved settings)
        findViewById(R.id.button_preview_success).setOnClickListener(v -> openPreview(KioskActivity.PREVIEW_SUCCESS));
        findViewById(R.id.button_preview_failure).setOnClickListener(v -> openPreview(KioskActivity.PREVIEW_FAILURE));

        // Debug mode: shows result code, message and transaction code on the kiosk screen
        debugSwitch.setChecked(getPrefs().getBoolean(KEY_DEBUG_MODE, false));
        debugSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                getPrefs().edit().putBoolean(KEY_DEBUG_MODE, isChecked).apply());

        loginLogoutButton.setOnClickListener(v -> {
            if (SumUpAPI.isLoggedIn()) {
                SumUpAPI.logout();
                Toast.makeText(this, getString(R.string.logged_out_success), Toast.LENGTH_SHORT).show();
                updateAccountSection();
            } else {
                login();
            }
        });

        cardReaderButton.setOnClickListener(v ->
                SumUpAPI.openCardReaderPage(SettingsActivity.this, REQUEST_CODE_CARD_READER_PAGE));
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateAccountSection();
    }

    @Override
    protected void onPause() {
        super.onPause();
        commitAffiliateKey();
    }

    /**
     * Saves the affiliate key if it was changed. A different key belongs to another app
     * registration, so the current SumUp session is ended.
     */
    private void commitAffiliateKey() {
        String affiliateKey = editAffiliateKey.getText().toString().trim();
        if (affiliateKey.equals(currentAffiliateKey)) {
            return;
        }
        if (!affiliateKey.isEmpty() && !validateInputString(affiliateKey)) {
            editAffiliateKey.setError(getText(R.string.invalid_affiliate_id_input));
            return;
        }
        editAffiliateKey.setError(null);
        getPrefs().edit().putString(KEY_AFFILIATE_ID, affiliateKey).apply();
        currentAffiliateKey = affiliateKey;
        if (SumUpAPI.isLoggedIn()) {
            SumUpAPI.logout();
            Toast.makeText(this, getText(R.string.affiliate_id_changed), Toast.LENGTH_SHORT).show();
        }
        updateAccountSection();
    }

    /** TextWatcher that only reports the new text. */
    private static final class SimpleTextWatcher implements android.text.TextWatcher {
        interface OnText {
            void onText(String text);
        }

        private final OnText onText;

        SimpleTextWatcher(OnText onText) {
            this.onText = onText;
        }

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
        }

        @Override
        public void afterTextChanged(android.text.Editable s) {
            onText.onText(s.toString());
        }
    }

    /** Kiosk appearance switches, logo, dimming and card reader keep-alive; all saved immediately. */
    private void setUpKioskOptions() {
        bindSwitch(R.id.switch_show_header, KEY_SHOW_HEADER, true);
        bindSwitch(R.id.switch_show_prompt, KEY_SHOW_PROMPT, true);
        bindSwitch(R.id.switch_other_amount, KEY_OTHER_AMOUNT, false);
        // The colour row of the "Other amount" button is shown only while the button is switched on
        SwitchCompat otherSwitch = findViewById(R.id.switch_other_amount);
        View otherColorRow = findViewById(R.id.row_other_amount_color);
        otherColorRow.setVisibility(otherSwitch.isChecked() ? View.VISIBLE : View.GONE);
        otherSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            getPrefs().edit().putBoolean(KEY_OTHER_AMOUNT, isChecked).apply();
            otherColorRow.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });

        findViewById(R.id.button_choose_logo).setOnClickListener(v -> {
            Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            pick.addCategory(Intent.CATEGORY_OPENABLE);
            pick.setType("image/*");
            startActivityForResult(pick, REQUEST_CODE_PICK_LOGO);
        });
        findViewById(R.id.button_remove_logo).setOnClickListener(v -> {
            Logo.delete(this);
            updateLogoPreview();
        });
        updateLogoPreview();

        bindMinutesSlider(R.id.seek_dim, R.id.label_dim, KEY_DIM_MINUTES, DEFAULT_DIM_MINUTES,
                R.string.dim_when_idle, R.string.dim_minutes);
        // Screen off when idle: Off (screen kept on) or 15 minutes - 12 hours, in 15-minute steps
        SeekBar screenOff = findViewById(R.id.seek_screen_off);
        TextView screenOffLabel = findViewById(R.id.label_screen_off);
        screenOff.setProgress(Math.round(getPrefs().getInt(KEY_SCREEN_OFF_MINUTES, 0)
                / (float) SCREEN_OFF_STEP_MINUTES));
        Runnable updateScreenOffLabel = () -> screenOffLabel.setText(
                getString(R.string.label_value, getString(R.string.screen_off_when_idle),
                        (screenOff.getProgress() == 0 ? getString(R.string.dim_off)
                        : formatDuration(screenOff.getProgress() * SCREEN_OFF_STEP_MINUTES))));
        updateScreenOffLabel.run();
        screenOff.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateScreenOffLabel.run();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                getPrefs().edit().putInt(KEY_SCREEN_OFF_MINUTES,
                        seekBar.getProgress() * SCREEN_OFF_STEP_MINUTES).apply();
            }
        });

        // Text size of the amounts on the kiosk buttons: slider 0-80 = 20-100 sp
        SeekBar textSize = findViewById(R.id.seek_button_text_size);
        TextView textSizeLabel = findViewById(R.id.label_button_text_size);
        textSize.setProgress(getPrefs().getInt(KEY_BUTTON_TEXT_SIZE, DEFAULT_BUTTON_TEXT_SIZE)
                - MIN_BUTTON_TEXT_SIZE);
        Runnable updateTextSizeLabel = () -> {
            int size = textSize.getProgress() + MIN_BUTTON_TEXT_SIZE;
            textSizeLabel.setText(getString(R.string.label_value, getString(R.string.button_text_size),
                    String.valueOf(size)));
            // The label itself shows the chosen size (capped, so the screen stays usable)
            textSizeLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, Math.min(size, 40));
        };
        updateTextSizeLabel.run();
        textSize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateTextSizeLabel.run();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                getPrefs().edit().putInt(KEY_BUTTON_TEXT_SIZE,
                        seekBar.getProgress() + MIN_BUTTON_TEXT_SIZE).apply();
            }
        });

        // Brightness while dimmed: slider 0-49 = 1-50 %
        SeekBar brightness = findViewById(R.id.seek_dim_brightness);
        TextView brightnessLabel = findViewById(R.id.label_dim_brightness);
        brightness.setProgress(getPrefs().getInt(KEY_DIM_BRIGHTNESS, DEFAULT_DIM_BRIGHTNESS) - 1);
        Runnable updateBrightnessLabel = () -> brightnessLabel.setText(
                getString(R.string.label_value, getString(R.string.dim_brightness),
                        getString(R.string.percent_value, brightness.getProgress() + 1)));
        updateBrightnessLabel.run();
        brightness.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateBrightnessLabel.run();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                getPrefs().edit().putInt(KEY_DIM_BRIGHTNESS, seekBar.getProgress() + 1).apply();
            }
        });
        bindMinutesSlider(R.id.seek_reader_keepalive, R.id.label_reader_keepalive,
                KEY_READER_KEEPALIVE_MINUTES, DEFAULT_READER_KEEPALIVE_MINUTES,
                R.string.reader_keepalive, R.string.reader_keepalive_every);
    }

    /** "45 min", "2 h", "2 h 30 min" in the app language. */
    private String formatDuration(int minutes) {
        int hours = minutes / 60;
        int rest = minutes % 60;
        if (hours == 0) {
            return getString(R.string.duration_minutes, rest);
        }
        return rest == 0 ? getString(R.string.duration_hours, hours)
                : getString(R.string.duration_hours_minutes, hours, rest);
    }

    private void bindSwitch(int switchId, String key, boolean defaultValue) {
        SwitchCompat sw = findViewById(switchId);
        sw.setChecked(getPrefs().getBoolean(key, defaultValue));
        sw.setOnCheckedChangeListener((buttonView, isChecked) ->
                getPrefs().edit().putBoolean(key, isChecked).apply());
    }

    /** A 0-60 minute slider with a label like "Dim the screen when idle: after 10 minutes" (0 = off). */
    private void bindMinutesSlider(int seekId, int labelId, String key, int defaultMinutes,
                                   int titleRes, int valueRes) {
        SeekBar seek = findViewById(seekId);
        TextView label = findViewById(labelId);
        seek.setProgress(getPrefs().getInt(key, defaultMinutes));
        Runnable updateLabel = () -> label.setText(getString(R.string.label_value, getString(titleRes),
                (seek.getProgress() == 0 ? getString(R.string.dim_off)
                : getString(valueRes, seek.getProgress()))));
        updateLabel.run();
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateLabel.run();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                getPrefs().edit().putInt(key, seekBar.getProgress()).apply();
            }
        });
    }

    private void updateLogoPreview() {
        ImageView preview = findViewById(R.id.image_logo_preview);
        preview.setImageBitmap(Logo.load(this));
        findViewById(R.id.button_remove_logo).setEnabled(Logo.exists(this));
    }

    /** Settings protection: none / PIN code / phone screen lock. */
    private void setUpSecurity() {
        Spinner spinner = findViewById(R.id.spinner_protection);
        Button setPinButton = findViewById(R.id.button_set_pin);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item,
                new String[]{getString(R.string.protection_none), getString(R.string.protection_pin),
                        getString(R.string.protection_screen_lock)});
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);

        String current = SettingsLock.mode(this);
        int currentIndex = 0;
        for (int i = 0; i < SettingsLock.MODES.length; i++) {
            if (SettingsLock.MODES[i].equals(current)) {
                currentIndex = i;
            }
        }
        spinner.setSelection(currentIndex, false);
        setPinButton.setVisibility(SettingsLock.MODE_PIN.equals(current) ? View.VISIBLE : View.GONE);

        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String chosen = SettingsLock.MODES[position];
                String previous = SettingsLock.mode(SettingsActivity.this);
                if (chosen.equals(previous)) {
                    return;
                }
                if (SettingsLock.MODE_SCREEN_LOCK.equals(chosen)
                        && !SettingsLock.isScreenLockAvailable(SettingsActivity.this)) {
                    Toast.makeText(SettingsActivity.this, R.string.screen_lock_not_set, Toast.LENGTH_LONG).show();
                    spinner.setSelection(indexOfMode(previous), false);
                    return;
                }
                if (SettingsLock.MODE_PIN.equals(chosen) && !SettingsLock.hasPin(SettingsActivity.this)) {
                    // A PIN must be set first; if cancelled, keep the previous protection
                    SettingsLock.setNewPin(SettingsActivity.this, ok -> {
                        if (ok) {
                            SettingsLock.setMode(SettingsActivity.this, chosen);
                            setPinButton.setVisibility(View.VISIBLE);
                        } else {
                            spinner.setSelection(indexOfMode(previous), false);
                        }
                    });
                    return;
                }
                SettingsLock.setMode(SettingsActivity.this, chosen);
                setPinButton.setVisibility(SettingsLock.MODE_PIN.equals(chosen) ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        setPinButton.setOnClickListener(v -> SettingsLock.setNewPin(this, ok -> { }));
    }

    private static int indexOfMode(String mode) {
        for (int i = 0; i < SettingsLock.MODES.length; i++) {
            if (SettingsLock.MODES[i].equals(mode)) {
                return i;
            }
        }
        return 0;
    }

    private void openPreview(String which) {
        Intent intent = new Intent(this, KioskActivity.class);
        intent.putExtra(KioskActivity.EXTRA_PREVIEW, which);
        startActivity(intent);
    }

    private void loadSavedColors() {
        SharedPreferences prefs = getPrefs();
        colors[0] = ButtonColors.parse(prefs.getString(KEY_COLOR_1, ButtonColors.DEFAULT_1));
        colors[1] = ButtonColors.parse(prefs.getString(KEY_COLOR_2, ButtonColors.DEFAULT_2));
        colors[2] = ButtonColors.parse(prefs.getString(KEY_COLOR_3, ButtonColors.DEFAULT_3));
        colors[3] = ButtonColors.parse(prefs.getString(KEY_COLOR_OTHER, ButtonColors.DEFAULT_OTHER));
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putIntArray(STATE_COLORS, colors);
    }

    private SharedPreferences getPrefs() {
        return getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
    }

    private void updateAccountSection() {
        textAccountStatus.setText(AccountStatus.describe(this));
        loginLogoutButton.setText(SumUpAPI.isLoggedIn()
                ? R.string.loggout_button_text
                : R.string.login_button_text);
    }

    private void login() {
        // Please go to https://me.sumup.com/developers to get your Affiliate Key by entering the
        // application ID of your app (com.church.donationbox, see applicationId in app/build.gradle)
        commitAffiliateKey(); // a key typed just now is used at once
        String savedKey = getPrefs().getString(KEY_AFFILIATE_ID, "").trim();

        if (savedKey.isEmpty()) {
            Toast.makeText(this, getString(R.string.affiliate_id_not_set), Toast.LENGTH_SHORT).show();
            return;
        }

        SumUpLogin sumupLogin = SumUpLogin.builder(savedKey).build();
        SumUpAPI.openLoginActivity(this, sumupLogin, REQUEST_CODE_LOGIN);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_PICK_LOGO) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                if (!Logo.save(this, data.getData())) {
                    Toast.makeText(this, R.string.logo_failed, Toast.LENGTH_LONG).show();
                }
                updateLogoPreview();
            }
            return;
        }
        if (requestCode != REQUEST_CODE_LOGIN && requestCode != REQUEST_CODE_CARD_READER_PAGE) {
            return;
        }

        updateAccountSection();

        // Show SumUp's message for errors (e.g. card reader page while logged out)
        Bundle extras = data != null ? data.getExtras() : null;
        if (extras != null
                && extras.getInt(SumUpAPI.Response.RESULT_CODE) != SumUpAPI.Response.ResultCode.SUCCESSFUL) {
            String message = extras.getString(SumUpAPI.Response.MESSAGE);
            if (message != null && !message.isEmpty()) {
                Toast.makeText(this, message, Toast.LENGTH_LONG).show();
            }
        }
    }

    private void loadSavedValues() {
        SharedPreferences prefs = getPrefs();

        // Load values with defaults if not present
        String amount1 = prefs.getString(KEY_AMOUNT_1, DEFAULT_AMOUNT_1);
        String amount2 = prefs.getString(KEY_AMOUNT_2, DEFAULT_AMOUNT_2);
        String amount3 = prefs.getString(KEY_AMOUNT_3, DEFAULT_AMOUNT_3);

        this.currentAffiliateKey = prefs.getString(KEY_AFFILIATE_ID, "");

        // Set values to EditText fields
        editAmount1.setText(amount1);
        editAmount2.setText(amount2);
        editAmount3.setText(amount3);
        editAffiliateKey.setText(currentAffiliateKey);
        editDisplayName.setText(prefs.getString(KEY_DISPLAY_NAME, ""));

        loadSavedColors();
    }

    private boolean validateInputNumber(String amountStr) {
        if (amountStr.isEmpty()) {
            return false;
        }

        try {
            // Try to parse as BigDecimal (this ensures it's a valid number)
            new java.math.BigDecimal(amountStr);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private boolean validateInputString(String valueStr) {
        if (valueStr.trim().isEmpty()) {
            return false;
        }

        return !valueStr.trim().matches(".*\\s.*"); // no whitespace inside
    }
}
