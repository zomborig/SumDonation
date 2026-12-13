package com.sumup.donationbox;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.widget.Button;

/**
 * Preset colours for the kiosk payment buttons, selectable in the settings.
 * The key is what is stored in SharedPreferences; each preset has a readable
 * text colour to go with its background.
 */
final class ButtonColors {

    static final String[] KEYS = {"blue", "gold", "green", "red", "purple", "graphite", "light"};

    private static final int[] NAMES = {
            R.string.color_blue, R.string.color_gold, R.string.color_green, R.string.color_red,
            R.string.color_purple, R.string.color_graphite, R.string.color_light};

    private static final int[] BACKGROUNDS = {
            0xFF0098D4, 0xFFFFCC00, 0xFF43A047, 0xFFE53935, 0xFF8E24AA, 0xFF263238, 0xFFECEFF1};

    private static final int[] TEXTS = {
            0xFFFFFFFF, 0xFF212121, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFF212121};

    // Defaults match the original layout: blue, gold, blue
    static final String DEFAULT_1 = "blue";
    static final String DEFAULT_2 = "gold";
    static final String DEFAULT_3 = "blue";

    private ButtonColors() {
    }

    static int indexOf(String key) {
        for (int i = 0; i < KEYS.length; i++) {
            if (KEYS[i].equals(key)) {
                return i;
            }
        }
        return 0;
    }

    static String[] names(Context context) {
        String[] names = new String[NAMES.length];
        for (int i = 0; i < NAMES.length; i++) {
            names[i] = context.getString(NAMES[i]);
        }
        return names;
    }

    /** Gives the button a rounded background in the chosen colour and a matching text colour. */
    static void apply(Button button, String key) {
        int i = indexOf(key);
        GradientDrawable background = new GradientDrawable();
        background.setColor(BACKGROUNDS[i]);
        background.setCornerRadius(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 16,
                button.getResources().getDisplayMetrics()));
        button.setBackground(background);
        button.setTextColor(TEXTS[i]);
    }
}
