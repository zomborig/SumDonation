package com.sumup.donationbox;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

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
    private int[] colors = new int[3];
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
    public static final String KEY_COLOR_1 = "color_1";
    public static final String KEY_COLOR_2 = "color_2";
    public static final String KEY_COLOR_3 = "color_3";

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
        Switch autoStartSwitch = findViewById(R.id.switch_auto_start_kiosk);
        Switch debugSwitch = findViewById(R.id.switch_debug_mode);
        colorButtons = new Button[]{
                findViewById(R.id.button_color_1),
                findViewById(R.id.button_color_2),
                findViewById(R.id.button_color_3)};
        EditText[] amountFields = {editAmount1, editAmount2, editAmount3};
        Button saveButton = findViewById(R.id.button_save_settings);

        // Load current values from SharedPreferences (only on first creation,
        // so a rotation keeps what the user typed)
        if (savedInstanceState == null) {
            loadSavedValues();
        } else {
            currentAffiliateKey = getPrefs().getString(KEY_AFFILIATE_ID, "");
            int[] saved = savedInstanceState.getIntArray(STATE_COLORS);
            if (saved != null && saved.length == 3) {
                colors = saved;
            } else {
                loadSavedColors();
            }
        }

        // Colour swatches: tap to open the colour picker (saved with the Save button)
        for (int i = 0; i < colorButtons.length; i++) {
            final int index = i;
            ButtonColors.apply(colorButtons[i], colors[i]);
            colorButtons[i].setOnClickListener(v -> ColorPickerDialog.show(this, colors[index],
                    amountFields[index].getText().toString().trim(),
                    color -> {
                        colors[index] = color;
                        ButtonColors.apply(colorButtons[index], color);
                    }));
        }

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
                    getPrefs().edit().putString(KEY_APP_LANGUAGE, code).commit();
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

        saveButton.setOnClickListener(v -> saveSettings());
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateAccountSection();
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
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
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
        String savedKey = getPrefs().getString(KEY_AFFILIATE_ID, "").trim();
        String typedKey = editAffiliateKey.getText().toString().trim();

        if (savedKey.isEmpty()) {
            Toast.makeText(this, getString(R.string.affiliate_id_not_set), Toast.LENGTH_SHORT).show();
            return;
        }
        if (!savedKey.equals(typedKey)) {
            // The login would use the old key: make the user save the new one first
            Toast.makeText(this, getString(R.string.save_affiliate_key_first), Toast.LENGTH_LONG).show();
            return;
        }

        SumUpLogin sumupLogin = SumUpLogin.builder(savedKey).build();
        SumUpAPI.openLoginActivity(this, sumupLogin, REQUEST_CODE_LOGIN);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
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

    private void saveSettings() {
        // Get values from EditText fields
        String amount1 = editAmount1.getText().toString().trim();
        String amount2 = editAmount2.getText().toString().trim();
        String amount3 = editAmount3.getText().toString().trim();
        String affiliateKey = editAffiliateKey.getText().toString().trim();

        // Validate input (ensure values are not empty and are valid numbers)
        if (!validateInputNumber(amount1) || !validateInputNumber(amount2) || !validateInputNumber(amount3)) {
            Toast.makeText(this, getText(R.string.invalid_amount_input), Toast.LENGTH_SHORT).show();
            return;
        }

        // Validate the affiliate key (not empty, no whitespace)
        if (!validateInputString(affiliateKey)) {
            Toast.makeText(this, getText(R.string.invalid_affiliate_id_input), Toast.LENGTH_SHORT).show();
            return;
        }

        // Save to SharedPreferences
        SharedPreferences.Editor editor = getPrefs().edit();

        editor.putString(KEY_AMOUNT_1, amount1);
        editor.putString(KEY_AMOUNT_2, amount2);
        editor.putString(KEY_AMOUNT_3, amount3);
        editor.putString(KEY_AFFILIATE_ID, affiliateKey);
        editor.putString(KEY_DISPLAY_NAME, editDisplayName.getText().toString().trim());
        editor.putString(KEY_COLOR_1, ButtonColors.toStored(colors[0]));
        editor.putString(KEY_COLOR_2, ButtonColors.toStored(colors[1]));
        editor.putString(KEY_COLOR_3, ButtonColors.toStored(colors[2]));

        // Apply changes
        if (editor.commit()) {
            Toast.makeText(this, getText(R.string.settings_saved), Toast.LENGTH_SHORT).show();
            if (!currentAffiliateKey.equals(affiliateKey) && SumUpAPI.isLoggedIn()) {
                Toast.makeText(this, getText(R.string.affiliate_id_changed), Toast.LENGTH_SHORT).show();
                SumUpAPI.logout();
            }
            finish(); // Close the activity after saving
        } else {
            Toast.makeText(this, getText(R.string.settings_save_failed), Toast.LENGTH_SHORT).show();
        }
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

        if (valueStr.trim().matches(".*\\s.*")) {
            return false; // Contains whitespace
        }
        return true;
    }
}
