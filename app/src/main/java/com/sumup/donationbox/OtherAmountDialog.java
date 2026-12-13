package com.sumup.donationbox;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.Configuration;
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
        boolean landscape = activity.getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        int screenHeight = activity.getResources().getDisplayMetrics().heightPixels;
        int pad = dp(activity, 16);

        // Portrait: title, amount and keypad under each other.
        // Landscape: the screen is too low for that, so title, amount and Cancel are on the left
        // and the keypad on the right.
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(landscape ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, landscape ? pad : 0);

        LinearLayout infoPanel = root;
        if (landscape) {
            infoPanel = new LinearLayout(activity);
            infoPanel.setOrientation(LinearLayout.VERTICAL);
            infoPanel.setGravity(Gravity.CENTER);
            infoPanel.setPadding(0, 0, pad, 0);
            root.addView(infoPanel, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));

            TextView title = new TextView(activity);
            title.setText(R.string.other_amount);
            title.setGravity(Gravity.CENTER);
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
            infoPanel.addView(title);
        }

        TextView display = new TextView(activity);
        display.setGravity(Gravity.CENTER);
        display.setTextSize(TypedValue.COMPLEX_UNIT_SP, 40);
        display.setTypeface(Typeface.DEFAULT_BOLD);
        display.setMaxLines(1);
        display.setPadding(0, landscape ? pad : 0, 0, pad);
        infoPanel.addView(display, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        Runnable refresh = () -> display.setText(digits.length() == 0 ? "–"
                : AmountFormat.format(activity, new BigDecimal(digits.toString()), currencyCode));
        refresh.run();

        GridLayout grid = new GridLayout(activity);
        grid.setColumnCount(3);
        root.addView(grid, landscape
                ? new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.4f)
                : new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        AlertDialog.Builder builder = new AlertDialog.Builder(activity).setView(root);
        if (!landscape) {
            builder.setTitle(R.string.other_amount)
                    .setNegativeButton(android.R.string.cancel, null);
        }
        AlertDialog dialog = builder.create();

        if (landscape) {
            Button cancel = new Button(activity);
            cancel.setText(android.R.string.cancel);
            cancel.setAllCaps(false);
            cancel.setOnClickListener(v -> dialog.dismiss());
            infoPanel.addView(cancel, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }

        // Key height: as large as fits on the screen (4 rows), at most 72 dp, at least 40 dp.
        // The reserve covers the dialog's margins and, in portrait, the title, amount and Cancel.
        int reserve = landscape ? dp(activity, 96) : dp(activity, 280);
        int keyHeight = Math.max(dp(activity, 40),
                Math.min(dp(activity, 72), (screenHeight - reserve) / 4));

        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "⌫", "0", "OK"};
        for (String key : keys) {
            Button button = new Button(activity);
            button.setText(key);
            button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
            button.setAllCaps(false);
            GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED, 1f), GridLayout.spec(GridLayout.UNDEFINED, 1f));
            params.width = 0;
            params.height = keyHeight;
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
            if (landscape) {
                // Use most of the width, so the keypad keys stay large
                dialog.getWindow().setLayout(
                        Math.round(activity.getResources().getDisplayMetrics().widthPixels * 0.9f),
                        WindowManager.LayoutParams.WRAP_CONTENT);
            }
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
