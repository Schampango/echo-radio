package de.polla.echoradio;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import java.util.Calendar;

/**
 * Nachtschaltung: zur eingestellten Zeit geht die Hintergrundbeleuchtung ganz aus
 * ({@link Backlight}), morgens wieder an. Antippen weckt das Display kurz auf.
 * Radio und Sprachsteuerung laufen nachts weiter.
 */
public final class NightMode extends BroadcastReceiver {

    private static final String TAG = "EchoRadio";
    static final String ACTION_START = "de.polla.echoradio.NIGHT_START";
    static final String ACTION_END = "de.polla.echoradio.NIGHT_END";
    /** An die App: Nacht hat begonnen oder ist vorbei. */
    static final String ACTION_CHANGED = "de.polla.echoradio.NIGHT_CHANGED";

    static boolean isNight(Context c) {
        return isNight(AppSettings.load(c));
    }

    static boolean isNight(AppSettings s) {
        if (!s.nightEnabled || s.nightStart == s.nightEnd) {
            return false;
        }
        Calendar now = Calendar.getInstance();
        int m = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        return s.nightStart < s.nightEnd
                ? m >= s.nightStart && m < s.nightEnd
                // ueber Mitternacht, z. B. 23:00 bis 06:00
                : m >= s.nightStart || m < s.nightEnd;
    }

    /** Wecker fuer den naechsten Beginn und das naechste Ende stellen (oder loeschen). */
    static void schedule(Context c) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent start = pending(c, ACTION_START);
        PendingIntent end = pending(c, ACTION_END);
        am.cancel(start);
        am.cancel(end);
        AppSettings s = AppSettings.load(c);
        if (!s.nightEnabled || s.nightStart == s.nightEnd) {
            return;
        }
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next(s.nightStart), start);
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next(s.nightEnd), end);
    }

    private static PendingIntent pending(Context c, String action) {
        Intent i = new Intent(c, NightMode.class).setAction(action);
        return PendingIntent.getBroadcast(c, action.hashCode(), i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Naechster Zeitpunkt (heute oder morgen) fuer Minuten nach Mitternacht. */
    private static long next(int minutes) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, minutes / 60);
        c.set(Calendar.MINUTE, minutes % 60);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        if (c.getTimeInMillis() <= System.currentTimeMillis() + 1000) {
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return c.getTimeInMillis();
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        // Die App schaltet die Beleuchtung selbst (Backlight), hier nur Bescheid geben
        Log.i(TAG, ACTION_START.equals(intent.getAction()) ? "Nachtschaltung: Beginn" : "Nachtschaltung: Ende");
        c.sendBroadcast(new Intent(ACTION_CHANGED).setPackage(c.getPackageName()));
        // Wecker fuer die naechste Nacht
        schedule(c);
    }
}
