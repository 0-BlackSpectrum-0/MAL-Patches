package app.spectre.extension;

import android.util.Log;

/**
 * Centralized Android log wrapper tagged "SpectreMAL".
 */
public final class SpectreLog {
    public static final String TAG = "SpectreMAL";

    private SpectreLog() {
    }

    public static void d(String message) {
        Log.d(TAG, message);
    }

    public static void i(String message) {
        Log.i(TAG, message);
    }

    public static void w(String message) {
        Log.w(TAG, message);
    }

    public static void e(String message, Throwable throwable) {
        if (throwable == null) {
            Log.e(TAG, message);
        } else {
            Log.e(TAG, message, throwable);
        }
    }
}
