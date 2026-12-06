package app.spectre.extension;

import android.content.Intent;
import android.net.Uri;

import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.net.URLEncoder;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Rewrites external myanimelist.net HTTP/HTTPS links into the app's internal
 * net.myanimelist://push_screen?screen=...&... scheme understood by CustomSchemeHelper.
 */
public final class MalUrlRouter {
    static final String EXTRA_ROUTED = "spectre_routed";

    private static final Set<String> MAL_HOSTS = new HashSet<>(Arrays.asList(
        "myanimelist.net",
        "www.myanimelist.net",
        "m.myanimelist.net"
    ));

    private MalUrlRouter() {
    }

    /**
     * Entry point hooked at the start of HomeActivity intent handling.
     * Rewrites external MAL URLs once and clears data on subsequent config recreations
     * so the screen is never pushed twice.
     */
    public static void routeIntent(Intent intent) {
        if (intent == null) return;

        if (intent.getBooleanExtra(EXTRA_ROUTED, false)) {
            SpectreLog.d("Skipping already-routed intent on recreation");
            intent.setData(null);
            return;
        }

        Uri data = intent.getData();
        if (data == null) return;

        String routedUrl = routeUrl(data.toString());
        if (routedUrl == null) return;

        Uri routedUri = Uri.parse(routedUrl);
        intent.setData(routedUri);
        intent.putExtra(EXTRA_ROUTED, true);
        SpectreLog.i("Routed " + data + " -> " + routedUri);
    }

    /**
     * Backwards-compatible Uri helper for callers expecting routed Uri or null.
     */
    public static Uri route(Uri data) {
        if (data == null) return null;
        String routed = routeUrl(data.toString());
        return routed != null ? Uri.parse(routed) : null;
    }

    /**
     * Pure JVM-testable URL router with no android.net.Uri or Log dependencies.
     *
     * Screen codes verified against CustomSchemeHelper / Router in MAL 2.3.15 & 2.3.16:
     * - S300 + anime_id -> Router.openAnimeDetailsWithWebView (https://myanimelist.net/anime/{id})
     * - S311 + manga_id -> Router.openMangaDetailsWithWebView (https://myanimelist.net/manga/{id})
     *   (Note: S301 opens PicturesActivity, not manga details.)
     * - Forum topics & all other MAL pages -> generic url= WebView fallback (avoids S309/S601 login gates)
     */
    public static String routeUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isEmpty()) return null;

        URI uri;
        try {
            uri = URI.create(rawUrl.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }

        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (scheme == null || host == null) return null;

        String lowerScheme = scheme.toLowerCase(Locale.ROOT);
        if (!"http".equals(lowerScheme) && !"https".equals(lowerScheme)) {
            return null;
        }

        String lowerHost = host.toLowerCase(Locale.ROOT);
        if (!MAL_HOSTS.contains(lowerHost)) {
            return null;
        }

        String path = uri.getPath();
        if (path == null) path = "";

        if ("/anime.php".equalsIgnoreCase(path)) {
            String id = extractQueryParam(uri.getRawQuery(), "id");
            if (isDigits(id)) {
                return "net.myanimelist://push_screen?screen=S300&anime_id=" + id;
            }
        } else if ("/manga.php".equalsIgnoreCase(path)) {
            String id = extractQueryParam(uri.getRawQuery(), "id");
            if (isDigits(id)) {
                return "net.myanimelist://push_screen?screen=S311&manga_id=" + id;
            }
        }

        String animeId = extractSecondSegmentId(path, "/anime/");
        if (animeId != null) {
            return "net.myanimelist://push_screen?screen=S300&anime_id=" + animeId;
        }

        String mangaId = extractSecondSegmentId(path, "/manga/");
        if (mangaId != null) {
            return "net.myanimelist://push_screen?screen=S311&manga_id=" + mangaId;
        }

        // Forum topics, profiles, clubs, characters, news, reviews, etc.: open via generic WebView route.
        try {
            String encoded = URLEncoder.encode(rawUrl.trim(), "UTF-8");
            return "net.myanimelist://push_screen?url=" + encoded;
        } catch (UnsupportedEncodingException e) {
            throw new AssertionError("UTF-8 unsupported", e);
        }
    }

    private static String extractSecondSegmentId(String path, String prefix) {
        String lowerPath = path.toLowerCase(Locale.ROOT);
        if (!lowerPath.startsWith(prefix)) return null;
        String rest = path.substring(prefix.length());
        int slash = rest.indexOf('/');
        String idPart = slash >= 0 ? rest.substring(0, slash) : rest;
        return isDigits(idPart) ? idPart : null;
    }

    private static String extractQueryParam(String rawQuery, String key) {
        if (rawQuery == null || rawQuery.isEmpty()) return null;
        String[] pairs = rawQuery.split("&");
        for (String pair : pairs) {
            int eq = pair.indexOf('=');
            String k = eq >= 0 ? pair.substring(0, eq) : pair;
            if (key.equals(k) && eq >= 0) {
                return pair.substring(eq + 1);
            }
        }
        return null;
    }

    private static boolean isDigits(String s) {
        if (s == null || s.isEmpty()) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < '0' || c > '9') return false;
        }
        return true;
    }
}
