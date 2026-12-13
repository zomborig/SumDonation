package com.sumup.donationbox;

import android.content.Context;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Currency;
import java.util.Locale;

/**
 * Formats donation amounts the way people expect in the main language,
 * e.g. "1 000 Ft" in Hungarian, "€10" in English, "10 €" in German.
 * Whole amounts are shown without decimals.
 */
final class AmountFormat {

    private AmountFormat() {
    }

    // A typical country per language, so the formatter knows the local currency symbol
    private static final String[][] COUNTRIES = {
            {"hu", "HU"}, {"en", "GB"}, {"de", "DE"}, {"fr", "FR"}, {"it", "IT"}, {"es", "ES"},
            {"pt", "PT"}, {"nl", "NL"}, {"pl", "PL"}, {"cs", "CZ"}, {"sk", "SK"}, {"ro", "RO"},
            {"hr", "HR"}, {"sl", "SI"}, {"bg", "BG"}, {"el", "GR"}, {"uk", "UA"}, {"ru", "RU"},
            {"sv", "SE"}, {"da", "DK"}, {"fi", "FI"}, {"nb", "NO"}, {"tr", "TR"}};

    private static Locale locale(Context context) {
        String language = Languages.main(context);
        String country = "";
        for (String[] entry : COUNTRIES) {
            if (entry[0].equals(language)) {
                country = entry[1];
            }
        }
        return new Locale(language, country);
    }

    static String format(Context context, BigDecimal amount, String currencyCode) {
        Locale locale = locale(context);

        try {
            NumberFormat format = NumberFormat.getCurrencyInstance(locale);
            format.setCurrency(Currency.getInstance(currencyCode));
            boolean whole = amount.stripTrailingZeros().scale() <= 0;
            format.setMinimumFractionDigits(whole ? 0 : 2);
            format.setMaximumFractionDigits(whole ? 0 : 2);
            // Non-breaking spaces: the amount and its currency always stay on one line
            return format.format(amount).replace(' ', '\u00A0');
        } catch (IllegalArgumentException e) {
            // Unknown currency code: plain number and code
            return NumberFormat.getNumberInstance(locale).format(amount) + " " + currencyCode;
        }
    }
}
