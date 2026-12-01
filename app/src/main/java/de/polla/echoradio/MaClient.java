package de.polla.echoradio;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Verbindung zu Music Assistant (HTTP-API, Bearer-Token).
 * Gespeichert werden Adresse, Server-ID und ein langlebiger Token, nie das Passwort.
 */
final class MaClient {

    private static final String TAG = "EchoRadio";
    private static final String PREFS = "music_assistant";

    /** Zustand fuer Anzeige. */
    static volatile String state = "nicht verbunden";
    /** Server-ID in dieser Sitzung schon geprueft? */
    private static volatile boolean serverChecked;

    private MaClient() {
    }

    // ------------------------------------------------------------------ Einstellungen

    static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static boolean configured(Context c) {
        return !prefs(c).getString("token", "").isEmpty() && !url(c).isEmpty();
    }

    static String url(Context c) {
        return prefs(c).getString("url", "");
    }

    static String user(Context c) {
        return prefs(c).getString("user", "");
    }

    /** Player, auf dem Musik aus dem Popup spielt. */
    static String playerId(Context c) {
        return prefs(c).getString("player_id", "");
    }

    static String playerName(Context c) {
        return prefs(c).getString("player_name", "");
    }

    static void setPlayer(Context c, String id, String name) {
        prefs(c).edit().putString("player_id", id == null ? "" : id)
                .putString("player_name", name == null ? "" : name).apply();
    }

    /** Webplayer von MA unsichtbar in Echo Radio laufen lassen (Echo Show als Lautsprecher). */
    static boolean webPlayer(Context c) {
        return prefs(c).getBoolean("web_player", true);
    }

    static void setWebPlayer(Context c, boolean on) {
        prefs(c).edit().putBoolean("web_player", on).apply();
    }

    static void logout(Context c) {
        prefs(c).edit().remove("token").remove("server_id").apply();
        serverChecked = false;
        state = "nicht verbunden";
    }

    static String normalizeUrl(String raw) {
        String u = raw == null ? "" : raw.trim();
        if (u.isEmpty()) {
            return u;
        }
        if (!u.startsWith("http://") && !u.startsWith("https://")) {
            u = "http://" + u;
        }
        while (u.endsWith("/")) {
            u = u.substring(0, u.length() - 1);
        }
        // Nur Host angegeben: MA-Standardport
        if (u.matches("https?://[^:/]+")) {
            u = u + ":8095";
        }
        return u;
    }

    // ------------------------------------------------------------------ Anmeldung

    /** Meldet sich an und speichert einen langlebigen Token. Wirft IOException mit lesbarer Meldung. */
    static void login(Context c, String rawUrl, String user, String password) throws IOException {
        String base = normalizeUrl(rawUrl);
        if (base.isEmpty()) {
            throw new IOException("Adresse fehlt");
        }
        JSONObject info = info(base);
        String serverId = info.optString("server_id", "");
        try {
            JSONObject body = new JSONObject().put("credentials",
                    new JSONObject().put("username", user).put("password", password));
            Object res = post(base + "/auth/login", null, body);
            if (!(res instanceof JSONObject) || !((JSONObject) res).optBoolean("success", true)
                    || ((JSONObject) res).optString("token", "").isEmpty()) {
                throw new IOException("Benutzername oder Passwort falsch");
            }
            String shortToken = ((JSONObject) res).getString("token");
            String token = shortToken;
            // Langlebiger Token fuer Integrationen (laeuft nicht nach 30 Tagen ohne Nutzung ab)
            try {
                Object t = command(base, shortToken, "auth/token/create",
                        new JSONObject().put("name", "Echo Radio"));
                if (t instanceof String && !((String) t).isEmpty()) {
                    token = (String) t;
                } else if (t instanceof JSONObject && !((JSONObject) t).optString("token").isEmpty()) {
                    token = ((JSONObject) t).optString("token");
                }
            } catch (IOException e) {
                Log.w(TAG, "MA: langlebiger Token nicht möglich, nutze Sitzungs-Token: " + e.getMessage());
            }
            prefs(c).edit()
                    .putString("url", base)
                    .putString("user", user)
                    .putString("token", token)
                    .putString("server_id", serverId)
                    .apply();
            serverChecked = true;
            state = "verbunden";
        } catch (JSONException e) {
            throw new IOException(e.getMessage(), e);
        }
    }

    static JSONObject info(String base) throws IOException {
        try {
            return new JSONObject(Http.getString(base + "/info"));
        } catch (JSONException e) {
            throw new IOException("Keine Music-Assistant-Antwort unter " + base);
        } catch (IOException e) {
            throw new IOException("Music Assistant unter " + base + " nicht erreichbar: " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------ Befehle

    /** Fuehrt einen API-Befehl aus; Ergebnis ist JSONObject, JSONArray, String, Zahl oder null. */
    static Object call(Context c, String command, JSONObject args) throws IOException {
        if (!configured(c)) {
            throw new IOException("Music Assistant ist nicht eingerichtet");
        }
        String base = url(c);
        if (!serverChecked) {
            // Token nur an den Server schicken, bei dem wir uns angemeldet haben
            String expected = prefs(c).getString("server_id", "");
            String actual = info(base).optString("server_id", "");
            if (!expected.isEmpty() && !expected.equals(actual)) {
                state = "anderer Server unter dieser Adresse – bitte neu anmelden";
                throw new IOException(state);
            }
            serverChecked = true;
        }
        // Abfragen im Sekundentakt nicht protokollieren, alles andere schon
        boolean quiet = command.endsWith("/get") || command.endsWith("library_items")
                || command.equals("music/recently_played_items");
        try {
            Object r = command(base, prefs(c).getString("token", ""), command, args);
            state = "verbunden";
            if (!quiet) {
                String text = String.valueOf(r);
                Log.i(TAG, "MA " + command + " " + args + " -> "
                        + (text.length() > 300 ? text.substring(0, 300) + " …" : text));
            }
            return r;
        } catch (IOException e) {
            if (e instanceof Http.StatusException && ((Http.StatusException) e).code == 401) {
                state = "Anmeldung abgelaufen – bitte neu anmelden";
            }
            Log.w(TAG, "MA " + command + " " + args + " FEHLER: " + e.getMessage());
            throw e;
        }
    }

    static Object call(Context c, String command) throws IOException {
        return call(c, command, new JSONObject());
    }

    private static Object command(String base, String token, String command, JSONObject args) throws IOException {
        try {
            JSONObject body = new JSONObject().put("command", command).put("args", args == null ? new JSONObject() : args);
            return post(base + "/api", token, body);
        } catch (JSONException e) {
            throw new IOException(e.getMessage(), e);
        }
    }

    private static Object post(String address, String token, JSONObject body) throws IOException {
        HttpURLConnection con = (HttpURLConnection) new URL(address).openConnection();
        try {
            con.setConnectTimeout(8000);
            con.setReadTimeout(20000);
            con.setRequestMethod("POST");
            con.setDoOutput(true);
            con.setRequestProperty("Content-Type", "application/json");
            con.setRequestProperty("User-Agent", Http.USER_AGENT);
            if (token != null) {
                con.setRequestProperty("Authorization", "Bearer " + token);
            }
            byte[] data = body.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream out = con.getOutputStream()) {
                out.write(data);
            }
            int code = con.getResponseCode();
            String text = read(code >= 400 ? con.getErrorStream() : con.getInputStream());
            if (code >= 400) {
                String msg = text;
                try {
                    Object o = new JSONTokener(text).nextValue();
                    if (o instanceof JSONObject) {
                        JSONObject e = (JSONObject) o;
                        msg = e.optString("error", e.optString("details", e.optString("message", text)));
                    }
                } catch (JSONException ignored) {
                    // Klartext
                }
                Log.w(TAG, "MA " + address + " -> " + code + ": " + msg);
                throw new Http.StatusException(code, msg);
            }
            if (text.trim().isEmpty()) {
                return null;
            }
            try {
                return new JSONTokener(text).nextValue();
            } catch (JSONException e) {
                return text;
            }
        } finally {
            con.disconnect();
        }
    }

    private static String read(InputStream in) throws IOException {
        if (in == null) {
            return "";
        }
        try (InputStream s = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16 * 1024];
            int n;
            while ((n = s.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            return out.toString("UTF-8");
        }
    }

    /** Musik in MA anhalten, z. B. wenn ein Radiosender startet. Laeuft im Hintergrund. */
    static void pauseAsync(Context c) {
        Context app = c.getApplicationContext();
        if (!configured(app) || playerId(app).isEmpty()) {
            return;
        }
        new Thread(() -> {
            try {
                call(app, "player_queues/pause", new JSONObject().put("queue_id", playerId(app)));
            } catch (Exception e) {
                Log.i(TAG, "MA anhalten: " + e.getMessage());
            }
        }, "ma-pause").start();
    }

    // ------------------------------------------------------------------ Hilfen fuer die Anzeige

    /** Bildadresse eines Eintrags (Titel, Album, Playlist, Warteschlangen-Eintrag). */
    static String imageUrl(Context c, JSONObject item, int size) {
        if (item == null) {
            return null;
        }
        JSONObject img = item.optJSONObject("image");
        if (img == null) {
            JSONObject meta = item.optJSONObject("metadata");
            JSONArray imgs = meta == null ? null : meta.optJSONArray("images");
            if (imgs != null) {
                for (int i = 0; i < imgs.length(); i++) {
                    JSONObject o = imgs.optJSONObject(i);
                    if (o != null && (img == null || "thumb".equals(o.optString("type")))) {
                        img = o;
                        if ("thumb".equals(o.optString("type"))) {
                            break;
                        }
                    }
                }
            }
        }
        if (img == null) {
            // Titel ohne eigenes Bild: das des Albums
            JSONObject album = item.optJSONObject("album");
            if (album != null && album != item) {
                return imageUrl(c, album, size);
            }
            return null;
        }
        String path = img.optString("path", "");
        if (path.isEmpty()) {
            return null;
        }
        if (img.optBoolean("remotely_accessible") && path.startsWith("http")) {
            return path;
        }
        try {
            return url(c) + "/imageproxy?path=" + URLEncoder.encode(path, "UTF-8")
                    + "&provider=" + URLEncoder.encode(img.optString("provider", ""), "UTF-8")
                    + "&size=" + size;
        } catch (java.io.UnsupportedEncodingException e) {
            return null;
        }
    }

    /** "Interpret A, Interpret B" */
    static String artists(JSONObject item) {
        if (item == null) {
            return "";
        }
        JSONArray a = item.optJSONArray("artists");
        if (a == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            String n = o == null ? a.optString(i) : o.optString("name");
            if (n != null && !n.isEmpty()) {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(n);
            }
        }
        return sb.toString();
    }

    /** Liste aus einem Ergebnis: Array direkt oder unter "items". */
    static JSONArray list(Object result) {
        if (result instanceof JSONArray) {
            return (JSONArray) result;
        }
        if (result instanceof JSONObject) {
            JSONArray a = ((JSONObject) result).optJSONArray("items");
            if (a != null) {
                return a;
            }
        }
        return new JSONArray();
    }
}
