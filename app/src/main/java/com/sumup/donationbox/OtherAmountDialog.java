package com.sumup.donationbox;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.math.BigDecimal;

/**
 * Large on-screen keypad for a custom donation amount (whole units, up to 7 digits).
 * Uses its own keys instead of the system keyboard, so the kiosk stays full-screen.
 */
final class OtherAmountDialog {

    interface OnAmount {
        void onAmount(BigDecimal amount);
    }

    private static final int MAX_DIGITS = 7;

    private OtherAmountDialog() {
    }

    static void show(Activity activity, String currencyCode, OnAmount onAmount) {
        StringBuilder digits = new StringBuilder();

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(activity, 16);
        root.setPadding(pad, pad, pad, 0);

        TextView display = new TextView(activity);
        display.setGravity(Gravity.CENTER);
        display.setTextSize(TypedValue.COMPLEX_UNIT_SP, 40);
        display.setTypeface(Typeface.DEFAULT_BOLD);
        display.setPadding(0, 0, 0, pad);
        root.addView(display);

        Runnable refresh = () -> display.setText(digits.length() == 0 ? "–"
                : AmountFormat.format(activity, new BigDecimal(digits.toString()), currencyCode));
        refresh.run();

        GridLayout grid = new GridLayout(activity);
        grid.setColumnCount(3);
        root.addView(grid, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(R.string.other_amount)
                .setView(root)
                .setNegativeButton(android.R.string.cancel, null)
                .create();

        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "⌫", "0", "OK"};
        for (String key : keys) {
            Button button = new Button(activity);
            button.setText(key);
            button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
            button.setAllCaps(false);
            GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED, 1f), GridLayout.spec(GridLayout.UNDEFINED, 1f));
            params.width = 0;
            params.height = dp(activity, 72);
            button.setLayoutParams(params);

            button.setOnClickListener(v -> {
                if ("OK".equals(key)) {
                    if (digits.length() == 0 || new BigDecimal(digits.toString()).signum() <= 0) {
                        Toast.makeText(activity, R.string.other_amount_invalid, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    dialog.dismiss();
                    onAmount.onAmount(new BigDecimal(digits.toString()));
                } else if ("⌫".equals(key)) {
                    if (digits.length() > 0) {
                        digits.setLength(digits.length() - 1);
                    }
                } else if (digits.length() < MAX_DIGITS && !(digits.length() == 0 && "0".equals(key))) {
                    digits.append(key);
                }
                refresh.run();
            });
            grid.addView(button);
        }

        // Keep the kiosk's full-screen mode while the dialog is open
        if (dialog.getWindow() != null) {
            dialog.getWindow().setFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        }
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().getDecorView().setSystemUiVisibility(
                    activity.getWindow().getDecorView().getSystemUiVisibility());
            dialog.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        }
    }

    private static int dp(Activity activity, int value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                activity.getResources().getDisplayMetrics()));
    }
}
