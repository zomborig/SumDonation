package com.sumup.donationbox;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * The logo shown in the kiosk header. The chosen image is scaled down and copied into the
 * app's own storage, so it stays available even if the original is deleted.
 */
final class Logo {

    private static final String FILE_NAME = "logo.png";
    private static final int MAX_SIZE_PX = 512;

    private Logo() {
    }

    static File file(Context context) {
        return new File(context.getFilesDir(), FILE_NAME);
    }

    static boolean exists(Context context) {
        return file(context).exists();
    }

    /** The saved logo, or null if there is none. */
    static Bitmap load(Context context) {
        File file = file(context);
        return file.exists() ? BitmapFactory.decodeFile(file.getAbsolutePath()) : null;
    }

    static void delete(Context context) {
        //noinspection ResultOfMethodCallIgnored
        file(context).delete();
    }

    /** Copies the picked image (scaled to at most 512 px) into the app. False if it cannot be read. */
    static boolean save(Context context, Uri uri) {
        try {
            // First pass: only the size, to pick a down-sampling factor
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                BitmapFactory.decodeStream(in, null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return false;
            }
            int sample = 1;
            while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIZE_PX) {
                sample *= 2;
            }

            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = sample;
            Bitmap bitmap;
            try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                bitmap = BitmapFactory.decodeStream(in, null, options);
            }
            if (bitmap == null) {
                return false;
            }

            float scale = Math.min(1f, (float) MAX_SIZE_PX / Math.max(bitmap.getWidth(), bitmap.getHeight()));
            if (scale < 1f) {
                bitmap = Bitmap.createScaledBitmap(bitmap,
                        Math.round(bitmap.getWidth() * scale), Math.round(bitmap.getHeight() * scale), true);
            }

            try (FileOutputStream out = new FileOutputStream(file(context))) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out); // PNG keeps transparency
            }
            return true;
        } catch (IOException | SecurityException e) {
            return false;
        }
    }
}
