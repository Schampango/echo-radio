package de.polla.echoradio;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Schaltet die Hintergrundbeleuchtung des Displays ganz aus und wieder an.
 * Das Display bleibt fuer Android an, daher weckt ein Antippen es wieder auf.
 * Geschrieben wird ueber {@link LocalAdb}, weil eine normale App die Datei nicht aendern darf.
 */
final class Backlight {

    private static final String TAG = "EchoRadio";
    static final String FILE = "/sys/class/leds/lcd-backlight/brightness";
    /** Falls der alte Wert unbekannt ist. */
    private static final int FALLBACK = 120;
    private static final String PREFS = "backlight";

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    /** Was die App will; der Worker gleicht den tatsaechlichen Zustand daran an. */
    private static volatile boolean wantOff;
    private static boolean isOff;
    /** Letzter Fehler oder Zustand, fuer Weboberflaeche und Dialog. */
    static volatile String state = "bereit";
    /** Hat das Ausschalten schon einmal geklappt? */
    static volatile boolean works;

    private Backlight() {
    }

    static void off(Context c) {
        wantOff = true;
        WORKER.execute(() -> apply(c.getApplicationContext()));
    }

    static void on(Context c) {
        on(c, null);
    }

    /** Licht an; {@code after} laeuft danach (auch wenn es nicht geklappt hat). */
    static void on(Context c, Runnable after) {
        wantOff = false;
        Context app = c.getApplicationContext();
        WORKER.execute(() -> {
            apply(app);
            if (after != null) {
                after.run();
            }
        });
    }

    /**
     * Beim Start: Ist die App zuvor bei ausgeschaltetem Licht beendet worden, Licht wieder an.
     */
    static void restoreAfterRestart(Context c) {
        Context app = c.getApplicationContext();
        if (prefs(app).getBoolean("off", false)) {
            isOff = true;
            on(app);
        }
    }

    private static void apply(Context c) {
        boolean target = wantOff;
        if (target == isOff) {
            return;
        }
        try {
            if (target) {
                String out = run(c, "cat " + FILE + "; echo 0 > " + FILE + " && echo OK");
                int old = firstInt(out);
                SharedPreferences.Editor e = prefs(c).edit().putBoolean("off", true);
                if (old > 0) {
                    e.putInt("level", old);
                }
                e.apply();
                Log.i(TAG, "Beleuchtung aus (vorher " + old + ")");
            } else {
                int level = prefs(c).getInt("level", FALLBACK);
                run(c, "echo " + level + " > " + FILE + " && echo OK");
                prefs(c).edit().putBoolean("off", false).apply();
                Log.i(TAG, "Beleuchtung an (" + level + ")");
            }
            isOff = target;
            works = true;
            state = "bereit";
        } catch (IOException e) {
            Log.w(TAG, "Beleuchtung schalten fehlgeschlagen: " + e.getMessage());
            state = LocalAdb.state;
        }
    }

    /** Befehl ausfuehren; fehlen die Rechte, einmal adbd als root starten und wiederholen. */
    private static String run(Context c, String cmd) throws IOException {
        String out = LocalAdb.shell(c, cmd);
        if (out.contains("OK")) {
            return out;
        }
        if (out.contains("denied") || out.contains("Read-only")) {
            String r = LocalAdb.root(c);
            Log.i(TAG, "adb root: " + r.trim());
            if (r.contains("cannot") || r.contains("disabled")) {
                state = "keine Rechte: in den Entwickleroptionen „Gerootetes Debugging“ einschalten";
                throw new IOException(state);
            }
            // adbd startet neu
            try {
                Thread.sleep(3000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            out = LocalAdb.shell(c, cmd);
            if (out.contains("OK")) {
                return out;
            }
        }
        throw new IOException("Beleuchtung: " + out.trim());
    }

    private static int firstInt(String s) {
        for (String line : s.split("\n")) {
            try {
                return Integer.parseInt(line.trim());
            } catch (NumberFormatException ignored) {
                // naechste Zeile
            }
        }
        return -1;
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
