package com.sumup.donationbox;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

/**
 * Main screen: login status, a large button to open the kiosk and a button for the settings.
 * Login, logout, card reader and amounts are all in {@link SettingsActivity}.
 */
public class MainActivity extends BaseActivity {

    private TextView mStatusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mStatusText = findViewById(R.id.text_status);

        Button openKioskModeButton = findViewById(R.id.button_open_kiosk_mode);
        // Open the kiosk even when logged out: KioskActivity asks for the login itself
        openKioskModeButton.setOnClickListener(v -> openKiosk());

        Button settingsButton = findViewById(R.id.button_settings);
        // The settings may be protected by a PIN code or the phone's screen lock
        settingsButton.setOnClickListener(v -> SettingsLock.unlock(this, this::openSettings));

        // Initialize SharedPreferences with default values if not already set
        initializeDefaultSettings();

        // Fresh app start (not a screen rotation / restore): go straight to the kiosk if enabled
        if (savedInstanceState == null) {
            SharedPreferences prefs = getSharedPreferences(SettingsActivity.PREFS_NAME, MODE_PRIVATE);
            if (prefs.getBoolean(SettingsActivity.KEY_AUTO_START_KIOSK, false)) {
                openKiosk();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Login state may have changed in the settings or in the kiosk
        mStatusText.setText(AccountStatus.describe(this));
    }

    private void openSettings() {
        startActivity(new Intent(MainActivity.this, SettingsActivity.class));
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        // Phone screen lock confirmed
        if (requestCode == SettingsLock.REQUEST_CODE_UNLOCK && resultCode == RESULT_OK) {
            openSettings();
        }
    }

    private void openKiosk() {
        startActivity(new Intent(MainActivity.this, KioskActivity.class));
    }

    private void initializeDefaultSettings() {
        SharedPreferences prefs = getSharedPreferences(SettingsActivity.PREFS_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        // Set default values if not already set
        if (!prefs.contains(SettingsActivity.KEY_AMOUNT_1)) {
            editor.putString(SettingsActivity.KEY_AMOUNT_1, SettingsActivity.DEFAULT_AMOUNT_1);
        }

        if (!prefs.contains(SettingsActivity.KEY_AMOUNT_2)) {
            editor.putString(SettingsActivity.KEY_AMOUNT_2, SettingsActivity.DEFAULT_AMOUNT_2);
        }

        if (!prefs.contains(SettingsActivity.KEY_AMOUNT_3)) {
            editor.putString(SettingsActivity.KEY_AMOUNT_3, SettingsActivity.DEFAULT_AMOUNT_3);
        }

        editor.apply();
    }
}
