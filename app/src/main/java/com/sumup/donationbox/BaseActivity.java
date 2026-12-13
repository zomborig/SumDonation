package com.sumup.donationbox;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;

import java.util.Locale;

/**
 * Applies the main language chosen in the settings (or the phone's language) to every screen,
 * and recreates the screen when the choice has changed meanwhile.
 */
public abstract class BaseActivity extends Activity {

    private String mAppliedLanguage;

    @Override
    protected void attachBaseContext(Context newBase) {
        mAppliedLanguage = Languages.chosenMain(newBase);
        if (mAppliedLanguage.isEmpty()) {
            super.attachBaseContext(newBase);
            return;
        }
        Configuration config = new Configuration(newBase.getResources().getConfiguration());
        config.setLocale(new Locale(mAppliedLanguage));
        super.attachBaseContext(newBase.createConfigurationContext(config));
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Main language changed in the settings while this screen was in the background
        if (!Languages.chosenMain(this).equals(mAppliedLanguage)) {
            recreate();
        }
    }
}
