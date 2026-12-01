package de.polla.echoradio;

import android.annotation.SuppressLint;
import android.content.Context;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

/**
 * Laesst den Webplayer von Music Assistant unsichtbar in Echo Radio laufen.
 * Damit erscheint der Echo Show in MA als Lautsprecher ("Web (Chrome on Android)").
 * Zum Anmelden wird dieselbe Ansicht kurz sichtbar in einem Dialog gezeigt.
 */
final class MaWebPlayer {

    private static final String TAG = "EchoRadio";
    private static WebView web;
    private static FrameLayout home;
    private static String loadedUrl;

    private MaWebPlayer() {
    }

    /** In der Hauptansicht unsichtbar einhaengen (1 x 1 Pixel), falls eingeschaltet. */
    static void attach(Context c, FrameLayout parent) {
        boolean moved = home != parent;
        home = parent;
        if (moved && web != null && web.getAlpha() == 0f) {
            hide(); // Oberflaeche neu aufgebaut: in die neue Hauptansicht umziehen
        }
        update(c);
    }

    /** Starten, stoppen oder neu laden je nach Einstellung. */
    @SuppressLint("SetJavaScriptEnabled")
    static void update(Context c) {
        boolean want = MaClient.webPlayer(c) && !MaClient.url(c).isEmpty();
        Log.i(TAG, "MA-Webplayer: " + (want ? "an" : "aus") + (home == null ? " (noch keine Ansicht)" : ""));
        if (!want) {
            destroy();
            return;
        }
        if (home == null) {
            return;
        }
        String url = MaClient.url(c);
        if (web == null) {
            web = new WebView(c);
            WebSettings s = web.getSettings();
            s.setJavaScriptEnabled(true);
            s.setDomStorageEnabled(true);
            s.setDatabaseEnabled(true);
            // Ton darf ohne Antippen starten
            s.setMediaPlaybackRequiresUserGesture(false);
            web.setWebViewClient(new WebViewClient());
            web.setWebChromeClient(new WebChromeClient() {
                @Override
                public boolean onConsoleMessage(android.webkit.ConsoleMessage m) {
                    // Meldungen der MA-Oberflaeche ins Log, zur Fehlersuche
                    Log.i(TAG, "MA-Web: " + m.messageLevel() + " " + m.message());
                    return true;
                }
            });
            web.setBackgroundColor(0xFFFFFFFF);
        }
        if (web.getParent() == null) {
            hide();
        }
        if (!url.equals(loadedUrl)) {
            loadedUrl = url;
            web.loadUrl(url);
            Log.i(TAG, "MA-Webplayer: lade " + url);
        }
    }

    /** Unsichtbar zurueck in die Hauptansicht. */
    static void hide() {
        if (web == null || home == null) {
            return;
        }
        detach();
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(1, 1);
        web.setAlpha(0f);
        web.setVisibility(View.VISIBLE);
        home.addView(web, 0, lp);
    }

    /** Sichtbar in einen Container haengen (zum Anmelden im Webplayer). */
    static WebView show(Context c, ViewGroup container) {
        update(c);
        if (web == null) {
            return null;
        }
        detach();
        web.setAlpha(1f);
        container.addView(web, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return web;
    }

    static void reload() {
        if (web != null) {
            web.reload();
        }
    }

    private static void detach() {
        if (web != null && web.getParent() instanceof ViewGroup) {
            ((ViewGroup) web.getParent()).removeView(web);
        }
    }

    static void destroy() {
        if (web != null) {
            detach();
            web.destroy();
            web = null;
            loadedUrl = null;
            Log.i(TAG, "MA-Webplayer: beendet");
        }
    }

    static boolean running() {
        return web != null;
    }
}
