package de.polla.echoradio;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Musik-Popup (Entwurf "Echo Radio – Musik-Popup"): Suche, Mediathek-Reiter, Mini-Player
 * und grosse "Laeuft gerade"-Ansicht, alles ueber Music Assistant.
 */
final class MusicPopup extends Dialog {

    private static final int BLUE = 0xFF00A0E3;
    private static final int INK = 0xFF1D2733;
    private static final int MUTED = 0xFF5B6875;
    private static final int SOFT = 0xFFF1F4F7;
    private static final int LINE = 0xFFE4E9EE;
    private static final String[] TABS = {"Playlists", "Alben", "Zuletzt gespielt", "Lieblingssongs"};
    private static final int[] COVER_COLORS = {0xFF00A0E3, 0xFFFB8C00, 0xFF43A047, 0xFF8E24AA, 0xFF546E7A,
            0xFFD81B60, 0xFF1565C0, 0xFF6D4C41, 0xFF00897B, 0xFFE53935};

    private final Activity activity;
    private final Runnable onInteraction;
    /** Laden von Listen und Suche. */
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    /** Befehle (Play, Pause …) eigener Faden, damit sie nicht hinter Abfragen warten. */
    private final ExecutorService commands = Executors.newSingleThreadExecutor();
    /** Zustandsabfrage im Sekundentakt. */
    private final ExecutorService poller = Executors.newSingleThreadExecutor();
    /** Sofortige Anzeige nach einem Tipp, bis MA den neuen Zustand meldet. */
    private boolean optimisticPlaying;
    private long optimisticUntil;
    private final Handler main = new Handler(Looper.getMainLooper());
    /** Einheit aus dem Entwurf (Karte 1120 px breit) auf das echte Display. */
    private float scale = 1f;
    private boolean alive = true;

    private FrameLayout content;
    private EditText search;
    private TextView playerButton;
    private final List<TextView> tabViews = new ArrayList<>();
    private int tab;
    private int generation;

    // Mini-Player
    private LinearLayout miniBar;
    private ImageView miniCover;
    private TextView miniTitle;
    private TextView miniSub;
    private View miniProgress;
    private FrameLayout miniProgressBox;
    private TextView miniPlay;

    // Laeuft gerade
    private boolean nowPlayingShown;
    private ImageView npCover;
    private TextView npTitle;
    private TextView npArtist;
    private TextView npAlbum;
    private SeekBar npSeek;
    private TextView npElapsed;
    private TextView npRemain;
    private TextView npPlay;
    private TextView npShuffle;
    private TextView npRepeat;
    private SeekBar npVolume;
    private boolean seeking;
    private boolean volumeTouch;

    // Zustand aus MA
    private JSONObject queue;
    private String lastCover;
    private long queueFetchedAt;
    private final Runnable poll = this::pollNow;

    MusicPopup(Activity activity, Runnable onInteraction) {
        super(activity, android.R.style.Theme_Translucent_NoTitleBar_Fullscreen);
        this.activity = activity;
        this.onInteraction = onInteraction;
    }

    static void open(Activity activity, Runnable onInteraction) {
        if (!MaClient.configured(activity)) {
            new AlertDialog.Builder(activity)
                    .setTitle("Music Assistant")
                    .setMessage("Music Assistant ist noch nicht verbunden.\n\nIn der Weboberfläche unter "
                            + "„🎵 Music Assistant“ Adresse, Benutzername und Passwort eintragen.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }
        new MusicPopup(activity, onInteraction).show();
    }

    // ================================================================== Aufbau

    @Override
    protected void onCreate(android.os.Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window w = getWindow();
        if (w != null) {
            w.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
        DisplayMetrics dm = activity.getResources().getDisplayMetrics();
        int cardW = Math.round(dm.widthPixels * 0.875f);
        int cardH = Math.round(dm.heightPixels * 0.88f);
        scale = Math.min(cardW / 1120f, cardH / 704f);

        FrameLayout scrim = new FrameLayout(activity);
        scrim.setBackgroundColor(0x8C0F1720);
        scrim.setOnClickListener(v -> dismiss());

        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(round(Color.WHITE, u(28)));
        card.setClipToOutline(true);
        card.setClickable(true); // Klicks auf die Karte schliessen nicht
        card.setElevation(u(24));
        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(cardW, cardH, Gravity.CENTER);
        scrim.addView(card, cardLp);

        card.addView(buildHeader());
        content = new FrameLayout(activity);
        card.addView(content, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        card.addView(buildMiniBar());

        setContentView(scrim);
        showBrowse(0);
        pollNow();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (ev.getActionMasked() == MotionEvent.ACTION_DOWN && onInteraction != null) {
            onInteraction.run();
        }
        return super.dispatchTouchEvent(ev);
    }

    @Override
    public void dismiss() {
        alive = false;
        main.removeCallbacksAndMessages(null);
        worker.shutdownNow();
        commands.shutdownNow();
        poller.shutdownNow();
        super.dismiss();
    }

    private View buildHeader() {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(u(28), u(24), u(28), u(8));

        LinearLayout field = new LinearLayout(activity);
        field.setGravity(Gravity.CENTER_VERTICAL);
        field.setBackground(round(SOFT, u(32)));
        field.setPadding(u(22), 0, u(14), 0);
        TextView lens = text("⌕", 30, MUTED, false);
        field.addView(lens);
        search = new EditText(activity);
        search.setHint("Songs, Alben, Künstler, Playlists");
        search.setTextSize(TypedValue.COMPLEX_UNIT_PX, u(24));
        search.setTextColor(INK);
        search.setHintTextColor(0xFF8A96A3);
        search.setBackground(null);
        search.setSingleLine(true);
        search.setInputType(InputType.TYPE_CLASS_TEXT);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        search.setPadding(u(12), 0, u(12), 0);
        field.addView(search, new LinearLayout.LayoutParams(0, u(64), 1f));
        TextView clear = iconButton("✕", 22, MUTED, Color.TRANSPARENT, u(48));
        clear.setContentDescription("Suche leeren");
        clear.setOnClickListener(v -> {
            search.setText("");
            hideKeyboard();
            showBrowse(tab);
        });
        field.addView(clear);
        row.addView(field, new LinearLayout.LayoutParams(0, u(64), 1f));

        playerButton = pill("🔈 " + shortName(MaClient.playerName(activity)), false);
        playerButton.setContentDescription("Lautsprecher wählen");
        playerButton.setOnClickListener(v -> choosePlayer());
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, u(56));
        plp.setMarginStart(u(14));
        row.addView(playerButton, plp);

        TextView close = iconButton("✕", 28, INK, SOFT, u(64));
        close.setContentDescription("Schließen");
        close.setOnClickListener(v -> dismiss());
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(u(64), u(64));
        clp.setMarginStart(u(14));
        row.addView(close, clp);

        search.setOnEditorActionListener((v, actionId, ev) -> {
            boolean enter = ev != null && ev.getKeyCode() == KeyEvent.KEYCODE_ENTER && ev.getAction() == KeyEvent.ACTION_DOWN;
            if (actionId == EditorInfo.IME_ACTION_SEARCH || enter) {
                hideKeyboard();
                runSearch(search.getText().toString().trim());
                return true;
            }
            return false;
        });
        search.addTextChangedListener(new TextWatcher() {
            private final Runnable later = () -> {
                String q = search.getText().toString().trim();
                if (q.length() >= 2) {
                    runSearch(q);
                } else if (q.isEmpty()) {
                    showBrowse(tab);
                }
            };

            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                main.removeCallbacks(later);
                main.postDelayed(later, 700);
            }
        });
        return row;
    }

    private View buildMiniBar() {
        miniBar = new LinearLayout(activity);
        miniBar.setGravity(Gravity.CENTER_VERTICAL);
        miniBar.setPadding(u(28), u(16), u(28), u(16));
        miniBar.setBackgroundColor(0xFFFAFBFC);

        miniCover = cover(u(72), u(12));
        miniBar.addView(miniCover, new LinearLayout.LayoutParams(u(72), u(72)));

        LinearLayout texts = new LinearLayout(activity);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(u(20), 0, u(12), 0);
        miniTitle = text("Nichts in der Warteschlange", 22, INK, true);
        miniTitle.setSingleLine(true);
        miniTitle.setEllipsize(TextUtils.TruncateAt.END);
        miniSub = text("", 18, MUTED, false);
        miniSub.setSingleLine(true);
        miniSub.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(miniTitle);
        texts.addView(miniSub);
        miniProgressBox = new FrameLayout(activity);
        miniProgressBox.setBackground(round(0xFFDDE3E9, u(2)));
        miniProgress = new View(activity);
        miniProgress.setBackground(round(BLUE, u(2)));
        miniProgressBox.addView(miniProgress, new FrameLayout.LayoutParams(0, u(4)));
        LinearLayout.LayoutParams pb = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, u(4));
        pb.topMargin = u(10);
        texts.addView(miniProgressBox, pb);
        texts.setOnClickListener(v -> showNowPlaying());
        miniBar.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView prev = iconButton("⏮", 30, INK, Color.TRANSPARENT, u(64));
        prev.setContentDescription("Zurück");
        prev.setOnClickListener(v -> queueCmd("player_queues/previous", null));
        miniPlay = iconButton("▶", 32, Color.WHITE, BLUE, u(76));
        miniPlay.setContentDescription("Abspielen oder Pause");
        miniPlay.setOnClickListener(v -> queueCmd("player_queues/play_pause", null));
        TextView next = iconButton("⏭", 30, INK, Color.TRANSPARENT, u(64));
        next.setContentDescription("Weiter");
        next.setOnClickListener(v -> queueCmd("player_queues/next", null));
        TextView up = iconButton("⌃", 30, INK, Color.TRANSPARENT, u(64));
        up.setContentDescription("Wiedergabe groß anzeigen");
        up.setOnClickListener(v -> {
            if (nowPlayingShown) {
                showBrowse(tab);
            } else {
                showNowPlaying();
            }
        });
        miniBar.addView(prev, new LinearLayout.LayoutParams(u(64), u(64)));
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(u(76), u(76));
        pl.setMargins(u(6), 0, u(6), 0);
        miniBar.addView(miniPlay, pl);
        miniBar.addView(next, new LinearLayout.LayoutParams(u(64), u(64)));
        miniBar.addView(up, new LinearLayout.LayoutParams(u(64), u(64)));

        LinearLayout wrap = new LinearLayout(activity);
        wrap.setOrientation(LinearLayout.VERTICAL);
        View line = new View(activity);
        line.setBackgroundColor(LINE);
        wrap.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
        wrap.addView(miniBar);
        return wrap;
    }

    // ================================================================== Mediathek

    private void showBrowse(int which) {
        nowPlayingShown = false;
        tab = which;
        int gen = ++generation;
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);

        LinearLayout tabs = new LinearLayout(activity);
        tabs.setPadding(u(28), u(12), u(28), 0);
        tabViews.clear();
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            TextView t = pill(TABS[i], i == which);
            t.setOnClickListener(v -> showBrowse(idx));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, u(48));
            lp.setMarginEnd(u(10));
            tabs.addView(t, lp);
            tabViews.add(t);
        }
        box.addView(tabs);

        FrameLayout area = new FrameLayout(activity);
        area.addView(message("Lädt …"));
        box.addView(area, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContent(box);

        String command;
        JSONObject args = new JSONObject();
        try {
            switch (which) {
                case 1:
                    command = "music/albums/library_items";
                    args.put("limit", 100).put("order_by", "sort_name");
                    break;
                case 2:
                    command = "music/recently_played_items";
                    args.put("limit", 40);
                    break;
                case 3:
                    command = "music/tracks/library_items";
                    args.put("favorite", true).put("limit", 200).put("order_by", "sort_name");
                    break;
                default:
                    command = "music/playlists/library_items";
                    args.put("limit", 100).put("order_by", "sort_name");
                    break;
            }
        } catch (JSONException e) {
            return;
        }
        final String cmd = command;
        worker.execute(() -> {
            JSONArray items;
            String error = null;
            try {
                items = MaClient.list(MaClient.call(activity, cmd, args));
            } catch (Exception e) {
                // Manche Versionen kennen order_by nicht: ohne Sortierung noch einmal
                try {
                    args.remove("order_by");
                    items = MaClient.list(MaClient.call(activity, cmd, args));
                } catch (Exception e2) {
                    items = new JSONArray();
                    error = e2.getMessage();
                }
            }
            JSONArray result = items;
            String err = error;
            post(() -> {
                if (gen != generation) {
                    return;
                }
                area.removeAllViews();
                if (err != null) {
                    area.addView(message("Konnte nicht laden: " + err));
                } else if (result.length() == 0) {
                    area.addView(message(which == 3 ? "Noch keine Lieblingssongs in Music Assistant."
                            : "Hier ist noch nichts."));
                } else {
                    area.addView(grid(result, 5));
                }
            });
        });
    }

    /** Kacheln mit Cover, Name und Zusatz. */
    private View grid(JSONArray items, int columns) {
        ScrollView scroll = new ScrollView(activity);
        GridLayout g = new GridLayout(activity);
        g.setColumnCount(columns);
        g.setPadding(u(28), u(24), u(16), u(24));
        scroll.addView(g);
        g.post(() -> {
            int w = g.getWidth() - g.getPaddingLeft() - g.getPaddingRight();
            int cell = w / columns - u(24);
            if (cell <= 0) {
                return;
            }
            for (int i = 0; i < items.length(); i++) {
                JSONObject it = items.optJSONObject(i);
                if (it == null) {
                    continue;
                }
                g.addView(tile(it, cell, i), cellParams(cell));
            }
        });
        return scroll;
    }

    private GridLayout.LayoutParams cellParams(int cell) {
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = cell;
        lp.setMargins(0, 0, u(24), u(24));
        return lp;
    }

    private View tile(JSONObject it, int cell, int index) {
        LinearLayout t = new LinearLayout(activity);
        t.setOrientation(LinearLayout.VERTICAL);
        FrameLayout coverBox = new FrameLayout(activity);
        ImageView img = cover(cell, u(16));
        img.setBackground(round(COVER_COLORS[index % COVER_COLORS.length], u(16)));
        coverBox.addView(img, new FrameLayout.LayoutParams(cell, cell));
        TextView play = iconButton("▶", 22, INK, 0xEBFFFFFF, u(48));
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(u(48), u(48), Gravity.END | Gravity.BOTTOM);
        plp.setMargins(0, 0, u(12), u(12));
        play.setClickable(false);
        coverBox.addView(play, plp);
        t.addView(coverBox, new LinearLayout.LayoutParams(cell, cell));
        loadImage(img, MaClient.imageUrl(activity, it, 256), cell);

        TextView name = text(it.optString("name"), 20, INK, true);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setPadding(0, u(10), 0, 0);
        t.addView(name);
        TextView info = text(subtitle(it), 16, MUTED, false);
        info.setSingleLine(true);
        info.setEllipsize(TextUtils.TruncateAt.END);
        t.addView(info);
        t.setContentDescription(it.optString("name"));
        t.setOnClickListener(v -> playItem(it));
        return t;
    }

    private static String subtitle(JSONObject it) {
        String type = it.optString("media_type");
        String artists = MaClient.artists(it);
        switch (type) {
            case "track":
                return artists.isEmpty() ? "Song" : artists;
            case "album":
                return artists.isEmpty() ? "Album" : artists;
            case "playlist":
                String owner = it.optString("owner", "");
                return owner.isEmpty() ? "Playlist" : owner;
            case "artist":
                return "Künstler";
            case "radio":
                return "Radio";
            default:
                return artists;
        }
    }

    // ================================================================== Suche

    private void runSearch(String q) {
        if (q.isEmpty()) {
            showBrowse(tab);
            return;
        }
        nowPlayingShown = false;
        int gen = ++generation;
        FrameLayout area = new FrameLayout(activity);
        area.addView(message("Sucht nach „" + q + "“ …"));
        setContent(area);
        worker.execute(() -> {
            Object res = null;
            String error = null;
            try {
                JSONObject args = new JSONObject()
                        .put("search_query", q)
                        .put("media_types", new JSONArray().put("track").put("album").put("playlist").put("artist"))
                        .put("limit", 12);
                res = MaClient.call(activity, "music/search", args);
            } catch (Exception e) {
                error = e.getMessage();
            }
            Object r = res;
            String err = error;
            post(() -> {
                if (gen != generation) {
                    return;
                }
                area.removeAllViews();
                if (err != null || !(r instanceof JSONObject)) {
                    area.addView(message("Suche fehlgeschlagen: " + (err == null ? "keine Antwort" : err)));
                    return;
                }
                area.addView(searchResults((JSONObject) r));
            });
        });
    }

    private View searchResults(JSONObject r) {
        JSONArray tracks = r.optJSONArray("tracks");
        JSONArray albums = concat(r.optJSONArray("albums"), r.optJSONArray("playlists"));
        if ((tracks == null || tracks.length() == 0) && albums.length() == 0) {
            return message("Nichts gefunden.");
        }
        LinearLayout row = new LinearLayout(activity);
        row.setPadding(u(28), u(20), u(28), u(16));

        // Songs
        ScrollView left = new ScrollView(activity);
        LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        list.addView(heading("Songs"));
        if (tracks != null) {
            for (int i = 0; i < tracks.length(); i++) {
                JSONObject t = tracks.optJSONObject(i);
                if (t != null) {
                    list.addView(songRow(t, i));
                }
            }
        }
        left.addView(list);
        row.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 3f));

        // Alben und Playlists
        LinearLayout right = new LinearLayout(activity);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setPadding(u(32), 0, 0, 0);
        right.addView(heading("Alben & Playlists"));
        FrameLayout gridBox = new FrameLayout(activity);
        right.addView(gridBox, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        View g = grid(albums, 2);
        g.setPadding(0, 0, 0, 0);
        ((ViewGroup) ((ScrollView) g).getChildAt(0)).setPadding(0, u(4), 0, u(4));
        gridBox.addView(g);
        row.addView(right, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 2f));
        return row;
    }

    private View songRow(JSONObject t, int index) {
        LinearLayout r = new LinearLayout(activity);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, u(8), 0, u(8));
        ImageView img = cover(u(56), u(10));
        img.setBackground(round(COVER_COLORS[index % COVER_COLORS.length], u(10)));
        r.addView(img, new LinearLayout.LayoutParams(u(56), u(56)));
        loadImage(img, MaClient.imageUrl(activity, t, 128), u(56));
        LinearLayout tx = new LinearLayout(activity);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(u(16), 0, u(8), 0);
        TextView a = text(t.optString("name"), 20, INK, true);
        a.setSingleLine(true);
        a.setEllipsize(TextUtils.TruncateAt.END);
        TextView b = text(MaClient.artists(t) + (t.optInt("duration") > 0 ? " · " + time(t.optInt("duration")) : ""),
                16, MUTED, false);
        b.setSingleLine(true);
        b.setEllipsize(TextUtils.TruncateAt.END);
        tx.addView(a);
        tx.addView(b);
        r.addView(tx, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView next = iconButton("+", 26, MUTED, Color.TRANSPARENT, u(56));
        next.setContentDescription("Als Nächstes spielen");
        next.setOnClickListener(v -> playMedia(t.optString("uri"), "next", "Kommt als Nächstes"));
        TextView play = iconButton("▶", 22, 0xFF00739F, 0xFFE6F5FC, u(56));
        play.setContentDescription("Abspielen");
        play.setOnClickListener(v -> playItem(t));
        r.addView(next, new LinearLayout.LayoutParams(u(56), u(56)));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(u(56), u(56));
        plp.setMarginStart(u(8));
        r.addView(play, plp);
        r.setOnClickListener(v -> playItem(t));
        return r;
    }

    // ================================================================== Laeuft gerade

    private void showNowPlaying() {
        nowPlayingShown = true;
        ++generation;
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(u(48), u(20), u(48), u(28));

        int coverSize = u(400);
        npCover = cover(coverSize, u(24));
        npCover.setBackground(round(0xFF8E24AA, u(24)));
        npCover.setElevation(u(12));
        row.addView(npCover, new LinearLayout.LayoutParams(coverSize, coverSize));

        LinearLayout col = new LinearLayout(activity);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(u(48), 0, 0, 0);
        npTitle = text("", 40, INK, true);
        npTitle.setMaxLines(2);
        npTitle.setEllipsize(TextUtils.TruncateAt.END);
        npArtist = text("", 26, 0xFF3D4A57, false);
        npAlbum = text("", 20, MUTED, false);
        col.addView(npTitle);
        col.addView(npArtist);
        col.addView(npAlbum);

        npSeek = new SeekBar(activity);
        npSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean user) {
                if (user) {
                    npElapsed.setText(time(p));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
                seeking = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
                seeking = false;
                try {
                    queueCmd("player_queues/seek", new JSONObject().put("position", s.getProgress()));
                } catch (JSONException ignored) {
                    // nicht moeglich
                }
            }
        });
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, u(48));
        sp.topMargin = u(24);
        col.addView(npSeek, sp);
        LinearLayout times = new LinearLayout(activity);
        npElapsed = text("0:00", 18, MUTED, false);
        npRemain = text("", 18, MUTED, false);
        npRemain.setGravity(Gravity.END);
        times.addView(npElapsed, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        times.addView(npRemain, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(times);

        LinearLayout controls = new LinearLayout(activity);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        npShuffle = iconButton("⤮", 30, MUTED, Color.TRANSPARENT, u(64));
        npShuffle.setContentDescription("Zufällige Wiedergabe");
        npShuffle.setOnClickListener(v -> {
            boolean on = queue != null && queue.optBoolean("shuffle_enabled");
            try {
                queueCmd("player_queues/shuffle", new JSONObject().put("shuffle_enabled", !on));
            } catch (JSONException ignored) {
                // nicht moeglich
            }
        });
        TextView prev = iconButton("⏮", 40, INK, Color.TRANSPARENT, u(80));
        prev.setContentDescription("Zurück");
        prev.setOnClickListener(v -> queueCmd("player_queues/previous", null));
        npPlay = iconButton("▶", 44, Color.WHITE, BLUE, u(104));
        npPlay.setContentDescription("Abspielen oder Pause");
        npPlay.setOnClickListener(v -> queueCmd("player_queues/play_pause", null));
        TextView next = iconButton("⏭", 40, INK, Color.TRANSPARENT, u(80));
        next.setContentDescription("Weiter");
        next.setOnClickListener(v -> queueCmd("player_queues/next", null));
        npRepeat = iconButton("🔁", 28, MUTED, Color.TRANSPARENT, u(64));
        npRepeat.setContentDescription("Wiederholen");
        npRepeat.setOnClickListener(v -> {
            String cur = queue == null ? "off" : queue.optString("repeat_mode", "off");
            String nxt = "off".equals(cur) ? "all" : "all".equals(cur) ? "one" : "off";
            try {
                queueCmd("player_queues/repeat", new JSONObject().put("repeat_mode", nxt));
            } catch (JSONException ignored) {
                // nicht moeglich
            }
        });
        View[] cs = {npShuffle, prev, npPlay, next, npRepeat};
        int[] sizes = {64, 80, 104, 80, 64};
        for (int i = 0; i < cs.length; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(u(sizes[i]), u(sizes[i]));
            lp.weight = 0;
            if (i > 0) {
                lp.setMarginStart(u(18));
            }
            controls.addView(cs[i], lp);
        }
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = u(20);
        clp.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(controls, clp);

        LinearLayout vol = new LinearLayout(activity);
        vol.setGravity(Gravity.CENTER_VERTICAL);
        vol.addView(text("🔈", 24, MUTED, false));
        npVolume = new SeekBar(activity);
        npVolume.setMax(100);
        npVolume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean user) {
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
                volumeTouch = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
                volumeTouch = false;
                setVolume(s.getProgress());
            }
        });
        vol.addView(npVolume, new LinearLayout.LayoutParams(0, u(48), 1f));
        vol.addView(text("🔊", 24, MUTED, false));
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        vlp.topMargin = u(20);
        col.addView(vol, vlp);

        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        setContent(row);
        lastCover = null;
        render();
        pollNow();
    }

    // ================================================================== Abspielen

    private void playItem(JSONObject it) {
        String type = it.optString("media_type");
        String uri = it.optString("uri");
        // Einzelne Songs nach vorne, Alben und Playlists ersetzen die Warteschlange
        playMedia(uri, "track".equals(type) ? "play" : "replace", "Spielt: " + it.optString("name"));
    }

    private void playMedia(String uri, String option, String toast) {
        if (uri == null || uri.isEmpty()) {
            return;
        }
        if (!ensurePlayer()) {
            return;
        }
        // Eigenes Radio anhalten, sonst laufen beide
        PlayerService.stop(activity);
        android.util.Log.i("EchoRadio", "MA abspielen " + uri + " (" + option + ") auf "
                + MaClient.playerName(activity) + " [" + MaClient.playerId(activity) + "]");
        try {
            queueCmd("player_queues/play_media", new JSONObject()
                    .put("media", new JSONArray().put(uri))
                    .put("option", option));
            android.widget.Toast.makeText(activity, toast, android.widget.Toast.LENGTH_SHORT).show();
        } catch (JSONException ignored) {
            // nicht moeglich
        }
    }

    private void queueCmd(String command, JSONObject extra) {
        if (!ensurePlayer()) {
            return;
        }
        String q = MaClient.playerId(activity);
        // Knopf sofort umschalten, nicht erst nach der Antwort von MA
        boolean currentlyPlaying = isPlaying();
        if ("player_queues/play_pause".equals(command)) {
            optimistic(!currentlyPlaying);
        } else if ("player_queues/play_media".equals(command) || "player_queues/next".equals(command)
                || "player_queues/previous".equals(command)) {
            optimistic(true);
        } else if ("player_queues/pause".equals(command) || "player_queues/stop".equals(command)) {
            optimistic(false);
        }
        commands.execute(() -> {
            try {
                JSONObject args = extra == null ? new JSONObject() : extra;
                args.put("queue_id", q);
                MaClient.call(activity, command, args);
            } catch (Exception e) {
                post(() -> android.widget.Toast.makeText(activity, "Music Assistant: " + e.getMessage(),
                        android.widget.Toast.LENGTH_LONG).show());
            }
            post(() -> {
                main.removeCallbacks(poll);
                main.postDelayed(poll, 400);
            });
        });
    }

    private void optimistic(boolean playing) {
        optimisticPlaying = playing;
        optimisticUntil = SystemClock.elapsedRealtime() + 4000;
        render();
    }

    private boolean isPlaying() {
        boolean reported = queue != null && "playing".equals(queue.optString("state"));
        if (SystemClock.elapsedRealtime() < optimisticUntil) {
            if (reported == optimisticPlaying) {
                optimisticUntil = 0; // MA hat aufgeholt
            }
            return optimisticPlaying;
        }
        return reported;
    }

    private void setVolume(int level) {
        String p = MaClient.playerId(activity);
        if (p.isEmpty()) {
            return;
        }
        commands.execute(() -> {
            try {
                MaClient.call(activity, "players/cmd/volume_set",
                        new JSONObject().put("player_id", p).put("volume_level", level));
            } catch (Exception e) {
                post(() -> android.widget.Toast.makeText(activity, "Lautstärke: " + e.getMessage(),
                        android.widget.Toast.LENGTH_LONG).show());
            }
        });
    }

    private boolean ensurePlayer() {
        if (!MaClient.playerId(activity).isEmpty()) {
            return true;
        }
        choosePlayer();
        return false;
    }

    private void choosePlayer() {
        worker.execute(() -> {
            List<String> ids = new ArrayList<>();
            List<String> names = new ArrayList<>();
            String error = null;
            try {
                JSONArray all = MaClient.list(MaClient.call(activity, "players/all"));
                for (int i = 0; i < all.length(); i++) {
                    JSONObject p = all.optJSONObject(i);
                    // Versteckte nicht ausfiltern: MA versteckt Webplayer anderer Browser
                    if (p == null || !p.optBoolean("available", true) || !p.optBoolean("enabled", true)) {
                        continue;
                    }
                    ids.add(p.optString("player_id"));
                    names.add(p.optString("name"));
                }
            } catch (Exception e) {
                error = e.getMessage();
            }
            String err = error;
            post(() -> {
                if (err != null) {
                    android.widget.Toast.makeText(activity, "Lautsprecher: " + err, android.widget.Toast.LENGTH_LONG).show();
                    return;
                }
                List<String> labels = new ArrayList<>(names);
                labels.add("Webplayer anmelden (Echo Show als Lautsprecher) …");
                new AlertDialog.Builder(activity)
                        .setTitle(ids.isEmpty() ? "Kein Lautsprecher verfügbar – Echo Show als Lautsprecher anmelden?"
                                : "Spielen auf")
                        .setItems(labels.toArray(new String[0]), (d, which) -> {
                            if (which == ids.size()) {
                                openWebPlayerLogin();
                                return;
                            }
                            MaClient.setPlayer(activity, ids.get(which), names.get(which));
                            playerButton.setText("🔈 " + shortName(names.get(which)));
                            queue = null;
                            render();
                            pollNow();
                        })
                        .show();
            });
        });
    }

    /** MA-Oberflaeche sichtbar zeigen, damit man sich im Webplayer anmelden kann. */
    private void openWebPlayerLogin() {
        MaClient.setWebPlayer(activity, true);
        FrameLayout box = new FrameLayout(activity);
        if (MaWebPlayer.show(activity, box) == null) {
            android.widget.Toast.makeText(activity, "Webplayer nicht verfügbar", android.widget.Toast.LENGTH_LONG).show();
            return;
        }
        Dialog d = new Dialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        LinearLayout col = new LinearLayout(activity);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(Color.WHITE);
        LinearLayout bar = new LinearLayout(activity);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(u(20), u(10), u(20), u(10));
        TextView info = text("In Music Assistant anmelden. Danach erscheint der Echo Show dort als Lautsprecher.",
                18, INK, false);
        bar.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView done = pill("Fertig", true);
        done.setOnClickListener(v -> d.dismiss());
        bar.addView(done, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, u(56)));
        col.addView(bar);
        col.addView(box, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        d.setContentView(col);
        d.setOnDismissListener(x -> MaWebPlayer.hide());
        d.show();
    }

    // ================================================================== Zustand abfragen

    private void pollNow() {
        main.removeCallbacks(poll);
        if (!alive) {
            return;
        }
        String q = MaClient.playerId(activity);
        if (q.isEmpty()) {
            render();
            return;
        }
        poller.execute(() -> {
            JSONObject qs = null;
            int volume = -1;
            try {
                Object r = MaClient.call(activity, "player_queues/get", new JSONObject().put("queue_id", q));
                if (r instanceof JSONObject) {
                    qs = (JSONObject) r;
                }
                if (nowPlayingShown) {
                    Object p = MaClient.call(activity, "players/get", new JSONObject().put("player_id", q));
                    if (p instanceof JSONObject) {
                        volume = ((JSONObject) p).optInt("volume_level", -1);
                    }
                }
            } catch (Exception e) {
                // naechster Versuch beim naechsten Durchlauf
            }
            JSONObject res = qs;
            int vol = volume;
            post(() -> {
                queue = res;
                queueFetchedAt = SystemClock.elapsedRealtime();
                if (vol >= 0 && npVolume != null && !volumeTouch) {
                    npVolume.setProgress(vol);
                }
                render();
                main.postDelayed(poll, 1500);
            });
        });
    }

    /** Mini-Player und grosse Ansicht aus dem Warteschlangen-Zustand. */
    private void render() {
        JSONObject item = queue == null ? null : queue.optJSONObject("current_item");
        JSONObject media = item == null ? null : item.optJSONObject("media_item");
        boolean playing = isPlaying();
        String title = item == null ? (MaClient.playerId(activity).isEmpty() ? "Lautsprecher wählen" : "Nichts in der Warteschlange")
                : (media != null ? media.optString("name", item.optString("name")) : item.optString("name"));
        String artist = MaClient.artists(media);
        String speaker = shortName(MaClient.playerName(activity));
        miniTitle.setText(title);
        miniSub.setText((artist.isEmpty() ? "" : artist + " · ") + (speaker.isEmpty() ? "" : "auf " + speaker));
        miniPlay.setText(playing ? "⏸" : "▶");

        int duration = item == null ? 0 : Math.max(0, item.optInt("duration", media == null ? 0 : media.optInt("duration")));
        double elapsed = queue == null ? 0 : queue.optDouble("elapsed_time", 0);
        if (playing && "playing".equals(queue.optString("state"))) {
            elapsed += (SystemClock.elapsedRealtime() - queueFetchedAt) / 1000.0;
        }
        int pos = (int) Math.min(elapsed, duration > 0 ? duration : elapsed);
        int boxW = miniProgressBox.getWidth();
        ViewGroup.LayoutParams lp = miniProgress.getLayoutParams();
        lp.width = duration > 0 && boxW > 0 ? (int) (boxW * (pos / (float) duration)) : 0;
        miniProgress.setLayoutParams(lp);

        String img = item == null ? null : MaClient.imageUrl(activity, item.has("image") ? item : media, 512);
        if (img == null && media != null) {
            img = MaClient.imageUrl(activity, media, 512);
        }
        if (img != null && !img.equals(lastCover)) {
            lastCover = img;
            loadImage(miniCover, img, u(72));
            if (npCover != null && nowPlayingShown) {
                loadImage(npCover, img, u(400));
            }
        }

        if (nowPlayingShown && npTitle != null) {
            npTitle.setText(title);
            npArtist.setText(artist);
            JSONObject album = media == null ? null : media.optJSONObject("album");
            npAlbum.setText(album == null ? "" : album.optString("name"));
            npPlay.setText(playing ? "⏸" : "▶");
            if (!seeking) {
                npSeek.setMax(Math.max(1, duration));
                npSeek.setProgress(pos);
                npElapsed.setText(time(pos));
                npRemain.setText(duration > 0 ? "−" + time(duration - pos) : "");
            }
            boolean shuffle = queue != null && queue.optBoolean("shuffle_enabled");
            npShuffle.setTextColor(shuffle ? BLUE : MUTED);
            String rep = queue == null ? "off" : queue.optString("repeat_mode", "off");
            npRepeat.setText("one".equals(rep) ? "🔂" : "🔁");
            npRepeat.setAlpha("off".equals(rep) ? 0.45f : 1f);
        }
    }

    // ================================================================== Bausteine

    private void setContent(View v) {
        content.removeAllViews();
        content.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        npCover = nowPlayingShown ? npCover : null;
    }

    private TextView message(String s) {
        TextView t = text(s, 20, MUTED, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(u(40), u(40), u(40), u(40));
        return t;
    }

    private TextView heading(String s) {
        TextView t = text(s, 22, INK, true);
        t.setPadding(0, 0, 0, u(8));
        return t;
    }

    private TextView text(String s, int px, int color, boolean bold) {
        TextView t = new TextView(activity);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, u(px));
        t.setTextColor(color);
        if (bold) {
            t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }
        return t;
    }

    private TextView pill(String s, boolean selected) {
        TextView t = text(s, 20, selected ? Color.WHITE : INK, selected);
        t.setGravity(Gravity.CENTER);
        t.setPadding(u(24), 0, u(24), 0);
        GradientDrawable g = round(selected ? INK : Color.WHITE, u(24));
        if (!selected) {
            g.setStroke(Math.max(1, u(1)), 0xFFD5DCE3);
        }
        t.setBackground(g);
        return t;
    }

    private TextView iconButton(String symbol, int px, int color, int bg, int size) {
        TextView t = text(symbol, px, color, false);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        if (bg != Color.TRANSPARENT) {
            t.setBackground(round(bg, size / 2));
        }
        return t;
    }

    private ImageView cover(int size, int radius) {
        ImageView img = new ImageView(activity);
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        img.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radius);
            }
        });
        img.setClipToOutline(true);
        img.setBackground(round(0xFFDDE3E9, radius));
        return img;
    }

    private void loadImage(ImageView into, String url, int size) {
        if (url == null) {
            into.setImageDrawable(null);
            return;
        }
        into.setTag(url);
        LogoCache.load(activity, url, size, bmp -> {
            if (url.equals(into.getTag())) {
                into.setImageBitmap(bmp);
            }
        });
    }

    private static GradientDrawable round(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radius);
        return g;
    }

    private int u(int px) {
        return Math.max(1, Math.round(px * scale));
    }

    private void post(Runnable r) {
        main.post(() -> {
            if (alive) {
                r.run();
            }
        });
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) activity.getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(search.getWindowToken(), 0);
        }
    }

    private static JSONArray concat(JSONArray a, JSONArray b) {
        JSONArray out = new JSONArray();
        for (JSONArray x : new JSONArray[]{a, b}) {
            if (x != null) {
                for (int i = 0; i < x.length(); i++) {
                    out.put(x.opt(i));
                }
            }
        }
        return out;
    }

    private static String shortName(String name) {
        if (name == null || name.isEmpty()) {
            return "Lautsprecher";
        }
        return name.length() > 22 ? name.substring(0, 21) + "…" : name;
    }

    static String time(int seconds) {
        int s = Math.max(0, seconds);
        return s / 60 + ":" + String.format(java.util.Locale.ROOT, "%02d", s % 60);
    }
}
