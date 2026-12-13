package com.sumup.donationbox;

import android.content.Context;

import com.sumup.merchant.reader.api.SumUpAPI;
import com.sumup.merchant.reader.models.Merchant;

/**
 * Builds the one-line SumUp login status shown on the main and settings screens.
 * The SumUp SDK only exposes the merchant code and currency, so the readable name
 * is the display name the user enters in the settings.
 */
final class AccountStatus {

    private AccountStatus() {
    }

    /** The display name from the settings, or an empty string. */
    static String displayName(Context context) {
        return context.getSharedPreferences(SettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
                .getString(SettingsActivity.KEY_DISPLAY_NAME, "").trim();
    }

    static String describe(Context context) {
        if (!SumUpAPI.isLoggedIn()) {
            return context.getString(R.string.status_logged_out);
        }

        Merchant merchant = SumUpAPI.getCurrentMerchant();
        String merchantCode = context.getString(R.string.not_available);
        String currency = context.getString(R.string.not_available);
        if (merchant != null) {
            if (merchant.getMerchantCode() != null) {
                merchantCode = merchant.getMerchantCode();
            }
            if (merchant.getCurrency() != null) {
                currency = merchant.getCurrency().getIsoCode();
            }
        }

        String name = displayName(context);
        if (name.isEmpty()) {
            return context.getString(R.string.status_logged_in, merchantCode, currency);
        }
        return context.getString(R.string.status_logged_in_named, name, merchantCode, currency);
    }
}
