package com.sumup.donationbox;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * Protection of the settings: none, an app PIN code, or the phone's own screen lock
 * (PIN / pattern / password / fingerprint as set on the phone).
 * The PIN is stored only as a salted SHA-256 hash.
 */
final class SettingsLock {

    static final String MODE_NONE = "none";
    static final String MODE_PIN = "pin";
    static final String MODE_SCREEN_LOCK = "screen_lock";
    static final String[] MODES = {MODE_NONE, MODE_PIN, MODE_SCREEN_LOCK};

    static final int REQUEST_CODE_UNLOCK = 201;
    private static final int MIN_PIN_LENGTH = 4;

    private SettingsLock() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(SettingsActivity.PREFS_NAME, Context.MODE_PRIVATE);
    }

    static String mode(Context context) {
        return prefs(context).getString(SettingsActivity.KEY_PROTECTION, MODE_NONE);
    }

    static void setMode(Context context, String mode) {
        prefs(context).edit().putString(SettingsActivity.KEY_PROTECTION, mode).apply();
    }

    static boolean hasPin(Context context) {
        return !prefs(context).getString(SettingsActivity.KEY_PIN_HASH, "").isEmpty();
    }

    static boolean isScreenLockAvailable(Context context) {
        KeyguardManager keyguard = (KeyguardManager) context.getSystemService(Context.KEYGUARD_SERVICE);
        return keyguard != null && keyguard.isDeviceSecure();
    }

    /**
     * Asks for the PIN / screen lock if the settings are protected, then runs onUnlocked.
     * For the screen lock the caller must forward onActivityResult(REQUEST_CODE_UNLOCK, RESULT_OK)
     * to its own onUnlocked action.
     */
    @SuppressWarnings("deprecation")
    static void unlock(Activity activity, Runnable onUnlocked) {
        String mode = mode(activity);
        if (MODE_PIN.equals(mode) && hasPin(activity)) {
            askPin(activity, activity.getString(R.string.enter_pin), pin -> {
                if (checkPin(activity, pin)) {
                    onUnlocked.run();
                } else {
                    Toast.makeText(activity, R.string.pin_wrong, Toast.LENGTH_SHORT).show();
                }
            });
        } else if (MODE_SCREEN_LOCK.equals(mode) && isScreenLockAvailable(activity)) {
            KeyguardManager keyguard = (KeyguardManager) activity.getSystemService(Context.KEYGUARD_SERVICE);
            Intent intent = keyguard.createConfirmDeviceCredentialIntent(
                    activity.getString(R.string.settings_protected), null);
            if (intent != null) {
                activity.startActivityForResult(intent, REQUEST_CODE_UNLOCK);
            } else {
                onUnlocked.run();
            }
        } else {
            // No protection, no PIN set yet, or the phone's screen lock was removed meanwhile
            onUnlocked.run();
        }
    }

    /** Asks for a new PIN twice and saves it. onDone gets true if a PIN was saved. */
    static void setNewPin(Activity activity, OnResult onDone) {
        askPin(activity, activity.getString(R.string.enter_pin), first -> {
            if (first.length() < MIN_PIN_LENGTH) {
                Toast.makeText(activity, R.string.pin_too_short, Toast.LENGTH_LONG).show();
                onDone.onResult(false);
                return;
            }
            askPin(activity, activity.getString(R.string.repeat_pin), second -> {
                if (!first.equals(second)) {
                    Toast.makeText(activity, R.string.pin_mismatch, Toast.LENGTH_LONG).show();
                    onDone.onResult(false);
                    return;
                }
                savePin(activity, first);
                Toast.makeText(activity, R.string.pin_saved, Toast.LENGTH_SHORT).show();
                onDone.onResult(true);
            }, () -> onDone.onResult(false));
        }, () -> onDone.onResult(false));
    }

    interface OnResult {
        void onResult(boolean ok);
    }

    private interface OnPin {
        void onPin(String pin);
    }

    private static void askPin(Activity activity, String title, OnPin onPin) {
        askPin(activity, title, onPin, null);
    }

    private static void askPin(Activity activity, String title, OnPin onPin, Runnable onCancel) {
        EditText input = new EditText(activity);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setGravity(Gravity.CENTER);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);

        FrameLayout container = new FrameLayout(activity);
        int padding = Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 24,
                activity.getResources().getDisplayMetrics()));
        container.setPadding(padding, padding / 2, padding, 0);
        container.addView(input);

        new AlertDialog.Builder(activity)
                .setTitle(title)
                .setView(container)
                .setPositiveButton(android.R.string.ok, (d, w) -> onPin.onPin(input.getText().toString()))
                .setNegativeButton(android.R.string.cancel, (d, w) -> {
                    if (onCancel != null) {
                        onCancel.run();
                    }
                })
                .setOnCancelListener(d -> {
                    if (onCancel != null) {
                        onCancel.run();
                    }
                })
                .show();
        input.requestFocus();
    }

    private static void savePin(Context context, String pin) {
        byte[] saltBytes = new byte[16];
        new SecureRandom().nextBytes(saltBytes);
        String salt = toHex(saltBytes);
        prefs(context).edit()
                .putString(SettingsActivity.KEY_PIN_SALT, salt)
                .putString(SettingsActivity.KEY_PIN_HASH, hash(salt, pin))
                .apply();
    }

    private static boolean checkPin(Context context, String pin) {
        String salt = prefs(context).getString(SettingsActivity.KEY_PIN_SALT, "");
        String stored = prefs(context).getString(SettingsActivity.KEY_PIN_HASH, "");
        return !stored.isEmpty() && MessageDigest.isEqual(
                stored.getBytes(StandardCharsets.UTF_8), hash(salt, pin).getBytes(StandardCharsets.UTF_8));
    }

    private static String hash(String salt, String pin) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return toHex(digest.digest((salt + ":" + pin).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
