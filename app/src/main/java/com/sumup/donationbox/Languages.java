package com.sumup.donationbox;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The languages the app is translated to.
 * <ul>
 *   <li>Main language: chosen in the settings (or the phone's language). The whole app is shown
 *       in it, and it is the large first line of the thank-you / payment failed screen.</li>
 *   <li>Additional languages: shown smaller under the first line of those screens.</li>
 * </ul>
 * The texts come from the app's own translations (res/values-xx/strings.xml).
 */
final class Languages {

    // Language codes = resource folder suffixes (values-de, values-fr, ...)
    static final String[] CODES = {
            "hu", "en", "de", "fr", "it", "es", "pt", "nl", "pl", "cs", "sk", "ro",
            "hr", "sl", "bg", "el", "uk", "ru", "sv", "da", "fi", "nb", "tr"};

    // Language names, each written in its own language
    static final String[] NAMES = {
            "Magyar", "English", "Deutsch", "Français", "Italiano", "Español", "Português",
            "Nederlands", "Polski", "Čeština", "Slovenčina", "Română", "Hrvatski", "Slovenščina",
            "Български", "Ελληνικά", "Українська", "Русский", "Svenska", "Dansk", "Suomi",
            "Norsk", "Türkçe"};

    static final String DEFAULT_ADDITIONAL = "en,de";

    private Languages() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(SettingsActivity.PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** Main language chosen in the settings; "" means: follow the phone. */
    static String chosenMain(Context context) {
        return prefs(context).getString(SettingsActivity.KEY_APP_LANGUAGE, "");
    }

    /** The main language actually used: the chosen one, else the phone's, else English. */
    static String main(Context context) {
        String chosen = chosenMain(context);
        if (indexOf(chosen) >= 0) {
            return chosen;
        }
        String phone = Locale.getDefault().getLanguage();
        if ("no".equals(phone) || "nn".equals(phone)) {
            phone = "nb";
        }
        return indexOf(phone) >= 0 ? phone : "en";
    }

    /** Additional languages ticked in the settings, in list order (may include the main one). */
    static List<String> selectedAdditional(Context context) {
        String stored = "," + prefs(context).getString(SettingsActivity.KEY_THANKS_LANGUAGES, DEFAULT_ADDITIONAL) + ",";
        List<String> result = new ArrayList<>();
        for (String code : CODES) {
            if (stored.contains("," + code + ",")) {
                result.add(code);
            }
        }
        return result;
    }

    static void saveAdditional(Context context, boolean[] checked) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < CODES.length; i++) {
            if (checked[i]) {
                if (sb.length() > 0) {
                    sb.append(',');
                }
                sb.append(CODES[i]);
            }
        }
        prefs(context).edit().putString(SettingsActivity.KEY_THANKS_LANGUAGES, sb.toString()).apply();
    }

    static boolean[] additionalCheckedArray(Context context) {
        List<String> selected = selectedAdditional(context);
        boolean[] checked = new boolean[CODES.length];
        for (int i = 0; i < CODES.length; i++) {
            checked[i] = selected.contains(CODES[i]);
        }
        return checked;
    }

    /** E.g. "English, Deutsch" for the settings button; "–" if none. */
    static String additionalSummary(Context context) {
        StringBuilder sb = new StringBuilder();
        for (String code : selectedAdditional(context)) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(NAMES[indexOf(code)]);
        }
        return sb.length() == 0 ? "–" : sb.toString();
    }

    /** A string resource in the given language. */
    static String localized(Context context, String code, int resId) {
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(new Locale(code));
        Resources resources = context.createConfigurationContext(config).getResources();
        return resources.getString(resId);
    }

    /**
     * The given text in every additional language except the main one, on one line,
     * e.g. "Thank you  ·  Danke" (without the exclamation marks). Empty if none.
     */
    static String inAdditionalLanguages(Context context, int resId) {
        String main = main(context);
        StringBuilder sb = new StringBuilder();
        for (String code : selectedAdditional(context)) {
            if (code.equals(main)) {
                continue;
            }
            String text = localized(context, code, resId)
                    .replace("¡", "").replace("!", "").replace("！", "").trim();
            if (sb.length() > 0) {
                sb.append("  ·  ");
            }
            sb.append(text);
        }
        return sb.toString();
    }

    static int indexOf(String code) {
        for (int i = 0; i < CODES.length; i++) {
            if (CODES[i].equals(code)) {
                return i;
            }
        }
        return -1;
    }
}
