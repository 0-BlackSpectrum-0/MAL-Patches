package app.spectre.extension;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.webkit.WebView;

import java.util.Locale;

/**
 * Forces pure #000000 dark backgrounds in MAL WebView pages when night mode is active.
 */
public final class MalWebDark {

    private static final String SCRIPT =
        "(function(){"
            + "try{"
            + "var s=document.getElementById('spectre-mal-dark');"
            + "if(!s){"
            + "s=document.createElement('style');"
            + "s.id='spectre-mal-dark';"
            + "s.textContent="
            + "':root,html{color-scheme:dark!important;background-color:#000!important;}"
            + "body,body::before,html.dark-mode body,html.dark-mode body::before{background-color:#000!important;}"
            + ".anime-detail,.anime-detail .header::before,.anime-detail .header .status,.anime-detail .header .header-inner .swipe-area{background-color:#000!important;}"
            + ".profile,.profile .header .top-friend,.profile .header .join .edit{background-color:#000!important;}"
            + ".profile .header .user{background:#000!important;background-image:none!important;}"
            + ".profile .c-aboutme-accordion-btn{background:linear-gradient(180deg,rgba(0,0,0,0) 0,#000 50%)!important;}"
            + ".forum,.forum::before,.forum h2,.forum #section-header,.forum .cell,.forum .button,.forum button{background-color:#000!important;background:#000!important;}"
            + ".s001,.s002,.s003,.s005,.s005d,.s008,.s009,.s009 .notice,.s009 table tbody,.s010,.s010 table tbody,.videos .contents,.music-videos .music-videos-contents,.login_mfa,.login_mfa_recovery,.parent_email{background-color:#000!important;}"
            + "input,textarea,select{background-color:#000!important;}';"
            + "(document.head||document.documentElement).appendChild(s);"
            + "}"
            + "function isGrey(c){"
            + "if(!c||c==='transparent')return false;"
            + "var m=c.match(/^rgba?\\(\\s*(\\d+)\\s*,\\s*(\\d+)\\s*,\\s*(\\d+)(?:\\s*,\\s*([\\d.]+))?\\s*\\)$/i);"
            + "if(!m)return false;"
            + "var a=m[4]!==undefined?parseFloat(m[4]):1;"
            + "if(a<0.8)return false;"
            + "var r=+m[1],g=+m[2],b=+m[3];"
            + "if(r===0&&g===0&&b===0)return false;"
            + "var mx=Math.max(r,g,b),mn=Math.min(r,g,b);"
            + "return mx<=80&&(mx-mn)<=10;"
            + "}"
            + "function scanNode(el){"
            + "if(!el||el.nodeType!==1||el.__spDarkDone)return;"
            + "try{"
            + "var cs=getComputedStyle(el);"
            + "if(isGrey(cs.backgroundColor)){el.style.setProperty('background-color','#000','important');}"
            + "}catch(e){}"
            + "el.__spDarkDone=1;"
            + "}"
            + "function scanRoot(root){"
            + "if(!root)return;"
            + "if(root.nodeType===1)scanNode(root);"
            + "if(root.querySelectorAll){"
            + "var list=root.querySelectorAll('*');"
            + "var i=0;"
            + "function step(){"
            + "var end=Math.min(i+250,list.length);"
            + "for(;i<end;i++)scanNode(list[i]);"
            + "if(i<list.length)requestAnimationFrame(step);"
            + "}"
            + "step();"
            + "}"
            + "}"
            + "scanRoot(document.documentElement);"
            + "if(!window.__spectreDark){"
            + "window.__spectreDark=true;"
            + "var q=[];var t=null;"
            + "function flush(){"
            + "t=null;"
            + "var batch=q.splice(0,q.length);"
            + "for(var i=0;i<batch.length;i++)scanRoot(batch[i]);"
            + "}"
            + "var mo=new MutationObserver(function(muts){"
            + "for(var i=0;i<muts.length;i++){"
            + "var added=muts[i].addedNodes;"
            + "for(var j=0;j<added.length;j++){"
            + "if(added[j].nodeType===1)q.push(added[j]);"
            + "}"
            + "}"
            + "if(q.length&&!t)t=setTimeout(flush,80);"
            + "});"
            + "if(document.documentElement)mo.observe(document.documentElement,{childList:true,subtree:true});"
            + "}"
            + "}catch(e){}"
            + "})();";

    private MalWebDark() {
    }

    /**
     * Exposed for unit testing JS script presence.
     */
    public static String getScript() {
        return SCRIPT;
    }

    public static boolean isNightMode(Context context) {
        if (context == null) return false;
        int uiMode = context.getResources().getConfiguration().uiMode;
        return (uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    /**
     * Called from WebViewActivity.onCreate to eliminate initial grey/white flash and overscroll backing.
     */
    public static void prepareWebView(WebView webView) {
        if (webView == null) return;
        if (!isNightMode(webView.getContext())) return;
        webView.setBackgroundColor(Color.BLACK);
    }

    /**
     * Called from WebViewActivity$onCreate$2$1.onPageStarted and onPageFinished.
     */
    public static void inject(WebView webView) {
        if (webView == null) return;
        if (!isNightMode(webView.getContext())) return;
        webView.setBackgroundColor(Color.BLACK);
        try {
            webView.evaluateJavascript(SCRIPT, null);
        } catch (Throwable t) {
            SpectreLog.w("WebView dark inject failed: " + t.getMessage());
        }
    }

    /**
     * Pure Java equivalent of the JS isGrey() check, exposed so JVM unit tests can verify thresholds.
     * Supports rgb(...), rgba(...), and #RGB / #RRGGBB / #RRGGBBAA forms.
     */
    public static boolean isNeutralDarkGreyCssColor(String cssColor) {
        if (cssColor == null) return false;
        String s = cssColor.trim().toLowerCase(Locale.ROOT);
        if (s.isEmpty() || "transparent".equals(s)) return false;

        int r, g, b;
        double a = 1.0;

        if (s.startsWith("#")) {
            String hex = s.substring(1);
            try {
                if (hex.length() == 3) {
                    r = Integer.parseInt(hex.substring(0, 1) + hex.substring(0, 1), 16);
                    g = Integer.parseInt(hex.substring(1, 2) + hex.substring(1, 2), 16);
                    b = Integer.parseInt(hex.substring(2, 3) + hex.substring(2, 3), 16);
                } else if (hex.length() == 6 || hex.length() == 8) {
                    r = Integer.parseInt(hex.substring(0, 2), 16);
                    g = Integer.parseInt(hex.substring(2, 4), 16);
                    b = Integer.parseInt(hex.substring(4, 6), 16);
                    if (hex.length() == 8) {
                        a = Integer.parseInt(hex.substring(6, 8), 16) / 255.0;
                    }
                } else {
                    return false;
                }
            } catch (NumberFormatException e) {
                return false;
            }
        } else if (s.startsWith("rgb(") || s.startsWith("rgba(")) {
            int open = s.indexOf('(');
            int close = s.lastIndexOf(')');
            if (open < 0 || close <= open) return false;
            String[] parts = s.substring(open + 1, close).split(",");
            if (parts.length != 3 && parts.length != 4) return false;
            try {
                r = Integer.parseInt(parts[0].trim());
                g = Integer.parseInt(parts[1].trim());
                b = Integer.parseInt(parts[2].trim());
                if (parts.length == 4) {
                    a = Double.parseDouble(parts[3].trim());
                }
            } catch (NumberFormatException e) {
                return false;
            }
        } else {
            return false;
        }

        if (a < 0.8) return false;
        if (r == 0 && g == 0 && b == 0) return false;
        int mx = Math.max(r, Math.max(g, b));
        int mn = Math.min(r, Math.min(g, b));
        return mx <= 80 && (mx - mn) <= 10;
    }
}
