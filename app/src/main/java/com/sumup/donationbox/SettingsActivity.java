package com.sumup.donationbox;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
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
public class SettingsActivity extends Activity {

    private static final int REQUEST_CODE_LOGIN = 1;
    private static final int REQUEST_CODE_CARD_READER_PAGE = 4;

    private EditText editAmount1;
    private EditText editAmount2;
    private EditText editAmount3;
    private EditText editAffiliateKey;
    private EditText editDisplayName;
    private TextView textAccountStatus;
    private Button loginLogoutButton;
    private Spinner spinnerColor1;
    private Spinner spinnerColor2;
    private Spinner spinnerColor3;

    // Constants for SharedPreferences
    public static final String PREFS_NAME = "DonationBoxPrefs";
    public static final String KEY_AMOUNT_1 = "amount_1";
    public static final String KEY_AMOUNT_2 = "amount_2";
    public static final String KEY_AMOUNT_3 = "amount_3";
    public static final String KEY_AUTO_START_KIOSK = "auto_start_kiosk";
    public static final String KEY_DEBUG_MODE = "debug_mode";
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
        spinnerColor1 = findViewById(R.id.spinner_color_1);
        spinnerColor2 = findViewById(R.id.spinner_color_2);
        spinnerColor3 = findViewById(R.id.spinner_color_3);

        // Colour pickers: same preset list for all three buttons
        String[] colorNames = ButtonColors.names(this);
        for (Spinner spinner : new Spinner[]{spinnerColor1, spinnerColor2, spinnerColor3}) {
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                    android.R.layout.simple_spinner_item, colorNames);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinner.setAdapter(adapter);
        }
        Button saveButton = findViewById(R.id.button_save_settings);

        // Load current values from SharedPreferences (only on first creation,
        // so a rotation keeps what the user typed)
        if (savedInstanceState == null) {
            loadSavedValues();
        } else {
            currentAffiliateKey = getPrefs().getString(KEY_AFFILIATE_ID, "");
        }

        autoStartSwitch.setChecked(getPrefs().getBoolean(KEY_AUTO_START_KIOSK, false));
        autoStartSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                getPrefs().edit().putBoolean(KEY_AUTO_START_KIOSK, isChecked).apply());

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

        spinnerColor1.setSelection(ButtonColors.indexOf(prefs.getString(KEY_COLOR_1, ButtonColors.DEFAULT_1)));
        spinnerColor2.setSelection(ButtonColors.indexOf(prefs.getString(KEY_COLOR_2, ButtonColors.DEFAULT_2)));
        spinnerColor3.setSelection(ButtonColors.indexOf(prefs.getString(KEY_COLOR_3, ButtonColors.DEFAULT_3)));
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
        editor.putString(KEY_COLOR_1, ButtonColors.KEYS[spinnerColor1.getSelectedItemPosition()]);
        editor.putString(KEY_COLOR_2, ButtonColors.KEYS[spinnerColor2.getSelectedItemPosition()]);
        editor.putString(KEY_COLOR_3, ButtonColors.KEYS[spinnerColor3.getSelectedItemPosition()]);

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
