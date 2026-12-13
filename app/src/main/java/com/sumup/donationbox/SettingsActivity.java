package com.sumup.donationbox;

import android.os.Bundle;
import android.app.Activity;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import com.sumup.merchant.reader.api.SumUpAPI;

public class SettingsActivity extends Activity {

    private EditText editAmount1;
    private EditText editAmount2;
    private EditText editAmount3;
    private EditText editAffiliateKey;
    private Button saveButton;

    // Constants for SharedPreferences
    public static final String PREFS_NAME = "DonationBoxPrefs";
    public static final String KEY_AMOUNT_1 = "amount_1";
    public static final String KEY_AMOUNT_2 = "amount_2";
    public static final String KEY_AMOUNT_3 = "amount_3";

    public static final String KEY_AFFILIATE_ID = "affiliate_id";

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
        saveButton = findViewById(R.id.button_save_settings);

        // Load current values from SharedPreferences
        loadSavedAmounts();

        // Set save button click listener
        saveButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveAmounts();
            }
        });
    }

    private void loadSavedAmounts() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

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
    }

    private void saveAmounts() {
        // Get values from EditText fields
        String amount1 = editAmount1.getText().toString().trim();
        String amount2 = editAmount2.getText().toString().trim();
        String amount3 = editAmount3.getText().toString().trim();

        // Validate input (ensure values are not empty and are valid numbers)
        if (!validateInputNumber(amount1) || !validateInputNumber(amount2) || !validateInputNumber(amount3)) {
            Toast.makeText(this, getText(R.string.invalid_amount_input), Toast.LENGTH_SHORT).show();
            return;
        }

        // Validate input (ensure values are not empty and are valid numbers)
        if (!validateInputString(editAffiliateKey.getText().toString().trim())) {
            Toast.makeText(this, getText(R.string.invalid_affiliate_id_input), Toast.LENGTH_SHORT).show();
            return;
        }

        // Save to SharedPreferences
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        editor.putString(KEY_AMOUNT_1, amount1);
        editor.putString(KEY_AMOUNT_2, amount2);
        editor.putString(KEY_AMOUNT_3, amount3);

        editor.putString(KEY_AFFILIATE_ID, editAffiliateKey.getText().toString().trim());

        // Apply changes
        if (editor.commit()) {
            Toast.makeText(this, getText(R.string.settings_saved), Toast.LENGTH_SHORT).show();;
            if(!currentAffiliateKey.equals(editAffiliateKey.getText().toString().trim()) && SumUpAPI.isLoggedIn()){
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