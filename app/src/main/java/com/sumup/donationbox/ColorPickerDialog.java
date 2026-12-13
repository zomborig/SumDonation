package com.sumup.donationbox;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/**
 * Colour picker for the kiosk payment buttons: live preview, quick-pick colours,
 * R/G/B sliders and a hex field, all kept in sync.
 */
final class ColorPickerDialog {

    interface OnColorChosen {
        void onColorChosen(int color);
    }

    private final Activity mActivity;
    private final String mPreviewText;
    private final OnColorChosen mListener;

    private int mColor;
    private boolean mUpdating = false;

    private TextView mPreview;
    private SeekBar mSeekRed;
    private SeekBar mSeekGreen;
    private SeekBar mSeekBlue;
    private TextView mValueRed;
    private TextView mValueGreen;
    private TextView mValueBlue;
    private EditText mHex;

    private ColorPickerDialog(Activity activity, int initialColor, String previewText, OnColorChosen listener) {
        mActivity = activity;
        mColor = initialColor | 0xFF000000;
        mPreviewText = previewText;
        mListener = listener;
    }

    static void show(Activity activity, int initialColor, String previewText, OnColorChosen listener) {
        new ColorPickerDialog(activity, initialColor, previewText, listener).show();
    }

    private void show() {
        View content = mActivity.getLayoutInflater().inflate(R.layout.dialog_color_picker, null);

        mPreview = content.findViewById(R.id.color_preview);
        mPreview.setText(mPreviewText);
        mSeekRed = content.findViewById(R.id.seek_red);
        mSeekGreen = content.findViewById(R.id.seek_green);
        mSeekBlue = content.findViewById(R.id.seek_blue);
        mValueRed = content.findViewById(R.id.value_red);
        mValueGreen = content.findViewById(R.id.value_green);
        mValueBlue = content.findViewById(R.id.value_blue);
        mHex = content.findViewById(R.id.edit_hex);

        addPresets(content.findViewById(R.id.color_presets));

        SeekBar.OnSeekBarChangeListener sliderListener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && !mUpdating) {
                    setColor(Color.rgb(mSeekRed.getProgress(), mSeekGreen.getProgress(), mSeekBlue.getProgress()));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        };
        mSeekRed.setOnSeekBarChangeListener(sliderListener);
        mSeekGreen.setOnSeekBarChangeListener(sliderListener);
        mSeekBlue.setOnSeekBarChangeListener(sliderListener);

        mHex.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                // Apply only a complete "#RRGGBB" code
                if (!mUpdating && s.length() == 7 && s.charAt(0) == '#') {
                    try {
                        setColor(Color.parseColor(s.toString()));
                    } catch (IllegalArgumentException ignored) {
                        // not a valid colour yet
                    }
                }
            }
        });

        setColor(mColor);

        new AlertDialog.Builder(mActivity)
                .setTitle(R.string.button_color)
                .setView(content)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> mListener.onColorChosen(mColor))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void addPresets(LinearLayout container) {
        int size = dp(40);
        int margin = dp(6);
        for (int preset : ButtonColors.PRESETS) {
            View swatch = new View(mActivity);
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(preset);
            circle.setStroke(dp(1), 0x33000000);
            swatch.setBackground(circle);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
            params.setMargins(margin, margin, margin, margin);
            swatch.setLayoutParams(params);
            swatch.setOnClickListener(v -> setColor(preset));
            container.addView(swatch);
        }
    }

    /** Updates the preview, sliders and hex field without triggering each other. */
    private void setColor(int color) {
        mColor = color | 0xFF000000;
        mUpdating = true;

        mPreview.setBackground(ButtonColors.roundedBackground(mPreview, mColor, 16));
        mPreview.setTextColor(ButtonColors.textColorFor(mColor));

        mSeekRed.setProgress(Color.red(mColor));
        mSeekGreen.setProgress(Color.green(mColor));
        mSeekBlue.setProgress(Color.blue(mColor));
        mValueRed.setText(String.valueOf(Color.red(mColor)));
        mValueGreen.setText(String.valueOf(Color.green(mColor)));
        mValueBlue.setText(String.valueOf(Color.blue(mColor)));

        String hex = ButtonColors.toStored(mColor);
        if (!hex.equalsIgnoreCase(mHex.getText().toString())) {
            mHex.setText(hex);
            mHex.setSelection(hex.length());
        }

        mUpdating = false;
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                mActivity.getResources().getDisplayMetrics()));
    }
}
