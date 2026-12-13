package com.sumup.donationbox;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;

/**
 * Colours of the kiosk payment buttons. Any RGB colour can be chosen in the settings;
 * it is stored as "#RRGGBB". Older versions stored a preset name ("blue", "gold", ...),
 * which is still understood. The text colour (dark or white) is picked automatically
 * so the label stays readable.
 */
final class ButtonColors {

    // Quick-pick colours in the colour picker
    static final int[] PRESETS = {
            0xFF0098D4, 0xFF1565C0, 0xFF00897B, 0xFF43A047, 0xFFFFCC00, 0xFFFB8C00,
            0xFFE53935, 0xFFD81B60, 0xFF8E24AA, 0xFF5D4037, 0xFF263238, 0xFFECEFF1};

    // Names used by earlier versions of the app, mapped to their colours
    private static final String[] LEGACY_KEYS = {"blue", "gold", "green", "red", "purple", "graphite", "light"};
    private static final int[] LEGACY_COLORS = {
            0xFF0098D4, 0xFFFFCC00, 0xFF43A047, 0xFFE53935, 0xFF8E24AA, 0xFF263238, 0xFFECEFF1};

    // Defaults match the original layout: blue, gold, blue
    static final String DEFAULT_1 = "#0098D4";
    static final String DEFAULT_2 = "#FFCC00";
    static final String DEFAULT_3 = "#0098D4";
    static final String DEFAULT_OTHER = "#ECEFF1";

    private ButtonColors() {
    }

    /** Colour from a stored value ("#RRGGBB" or an old preset name); blue if unreadable. */
    static int parse(String stored) {
        if (stored != null && stored.startsWith("#")) {
            try {
                return Color.parseColor(stored) | 0xFF000000;
            } catch (IllegalArgumentException e) {
                return LEGACY_COLORS[0];
            }
        }
        for (int i = 0; i < LEGACY_KEYS.length; i++) {
            if (LEGACY_KEYS[i].equals(stored)) {
                return LEGACY_COLORS[i];
            }
        }
        return LEGACY_COLORS[0];
    }

    static String toStored(int color) {
        return String.format("#%06X", color & 0xFFFFFF);
    }

    /** Dark text on light colours, white text on dark colours. */
    static int textColorFor(int background) {
        double luminance = 0.299 * Color.red(background)
                + 0.587 * Color.green(background)
                + 0.114 * Color.blue(background);
        return luminance > 160 ? 0xFF212121 : 0xFFFFFFFF;
    }

    static GradientDrawable roundedBackground(View view, int color, float radiusDp) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, radiusDp,
                view.getResources().getDisplayMetrics()));
        // Thin outline so very light colours are still visible on a white screen
        background.setStroke(Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1,
                view.getResources().getDisplayMetrics())), 0x22000000);
        return background;
    }

    /** Gives the button a rounded background in the given colour and a readable text colour. */
    static void apply(Button button, int color) {
        button.setBackground(roundedBackground(button, color, 16));
        button.setTextColor(textColorFor(color));
    }

    static void apply(Button button, String stored) {
        apply(button, parse(stored));
    }
}
