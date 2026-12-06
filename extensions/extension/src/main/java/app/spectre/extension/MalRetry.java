package app.spectre.extension;

import android.app.Activity;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Recovers WebViewActivity when initial anime/manga/token API calls fail silently on cold start
 * (leaving the WebView empty and fabAdd hidden). Retries up to 2 times via Activity.recreate().
 */
public final class MalRetry {
    static final String EXTRA_RETRY_COUNT = "spectre_retry_count";
    static final int MAX_RETRIES = 2;
    static final long RETRY_DELAY_MS = 1200L;

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static final Set<Activity> PENDING_RECREATE =
        Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    private MalRetry() {
    }

    public static void onFailure(Activity activity, Throwable throwable) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        if (!PENDING_RECREATE.add(activity)) {
            SpectreLog.d("Retry already scheduled for current WebViewActivity instance");
            return;
        }

        Intent intent = activity.getIntent();
        int attempt = intent != null ? intent.getIntExtra(EXTRA_RETRY_COUNT, 0) : MAX_RETRIES;
        String errDesc = throwable != null ? throwable.getClass().getSimpleName() + ": " + throwable.getMessage() : "unknown";

        if (attempt >= MAX_RETRIES) {
            PENDING_RECREATE.remove(activity);
            SpectreLog.w("WebView API failure after " + attempt + " retries; giving up (" + errDesc + ")");
            return;
        }

        int nextAttempt = attempt + 1;
        if (intent != null) {
            intent.putExtra(EXTRA_RETRY_COUNT, nextAttempt);
        }
        SpectreLog.w(
            "WebView API failure (" + errDesc + "); scheduling recreate retry " + nextAttempt + "/" + MAX_RETRIES
        );

        MAIN_HANDLER.postDelayed(() -> {
            PENDING_RECREATE.remove(activity);
            if (!activity.isFinishing() && !activity.isDestroyed()) {
                SpectreLog.i("Executing recreate retry " + nextAttempt + "/" + MAX_RETRIES);
                activity.recreate();
            }
        }, RETRY_DELAY_MS);
    }
}
