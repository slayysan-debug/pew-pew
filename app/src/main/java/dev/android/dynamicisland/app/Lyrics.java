package dev.android.dynamicisland.app;

import android.content.*;
import android.graphics.*;
import android.media.MediaMetadata;
import android.media.session.*;
import android.os.*;
import android.view.*;
import dev.android.dynamicisland.settings.ModuleSettings;
import java.io.*;
import java.net.*;
import java.util.*;
import org.json.*;

/** Synced lyrics from lrclib.net: two lines in the music card and floating under the camera. */
public final class Lyrics {
    private static final class Line { long at; String text; Line(long a, String t) { at = a; text = t; } }
    private static Context ctx;
    private static Floating view;
    private static boolean expanded;
    private static String song = "";
    private static volatile List<Line> lines = new ArrayList<>();
    private static MediaController player;
    private static long checkedAt;
    private static final Handler main = new Handler(Looper.getMainLooper());

    private static SharedPreferences prefs() { return ModuleSettings.openStore(ctx); }
    public static boolean enabled() { return ctx != null && prefs().getBoolean("lyrics", true); }
    public static boolean floating() { return ctx != null && prefs().getBoolean("lyrics_float", false); }

    static void attach(Context service) {
        ctx = service;
        main.removeCallbacks(tick);
        main.post(tick);
    }

    static void detach() {
        main.removeCallbacks(tick);
        hide();
        ctx = null;
    }

    public static void toggle() {
        if (ctx != null) prefs().edit().putBoolean("lyrics_float", !floating()).apply();
    }

    public static void setExpanded(boolean value) {
        expanded = value;
        if (value) hide();
    }

    /** One slow check a second; the fast redraw only runs while the floating text is on screen. */
    private static final Runnable tick = new Runnable() {
        @Override public void run() {
            if (ctx == null) return;
            boolean awake = ctx.getSystemService(PowerManager.class).isInteractive();
            if (awake && enabled()) refresh();
            if (awake && enabled() && floating() && !expanded && playing() && !lines.isEmpty()) show();
            else hide();
            main.postDelayed(this, 1000);
        }
    };

    private static boolean playing() {
        PlaybackState s = player == null ? null : player.getPlaybackState();
        return s != null && s.getState() == PlaybackState.STATE_PLAYING;
    }

    private static void refresh() {
        long now = SystemClock.uptimeMillis();
        if (now - checkedAt < 900) return;
        checkedAt = now;
        try {
            List<MediaController> all = ctx.getSystemService(MediaSessionManager.class)
                    .getActiveSessions(new ComponentName(ctx, MediaAccess.class));
            player = all.isEmpty() ? null : all.get(0);
            for (MediaController c : all) {
                PlaybackState s = c.getPlaybackState();
                if (s != null && s.getState() == PlaybackState.STATE_PLAYING) { player = c; break; }
            }
        } catch (SecurityException e) {
            player = null;
        }
        MediaMetadata m = player == null ? null : player.getMetadata();
        if (m == null) return;
        String title = m.getString(MediaMetadata.METADATA_KEY_TITLE);
        String artist = m.getString(MediaMetadata.METADATA_KEY_ARTIST);
        long seconds = m.getLong(MediaMetadata.METADATA_KEY_DURATION) / 1000;
        if (title == null || artist == null) return;
        String key = title + "|" + artist;
        if (key.equals(song)) return;
        song = key;
        lines = new ArrayList<>();
        new Thread(() -> fetch(key, title, artist, seconds), "lyrics").start();
    }

    private static void fetch(String key, String title, String artist, long seconds) {
        try {
            URL url = new URL("https://lrclib.net/api/search?track_name=" + URLEncoder.encode(title, "UTF-8")
                    + "&artist_name=" + URLEncoder.encode(artist, "UTF-8"));
            HttpURLConnection c = (HttpURLConnection) url.openConnection();
            c.setConnectTimeout(6000);
            c.setReadTimeout(6000);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (InputStream in = c.getInputStream()) {
                byte[] b = new byte[8192];
                for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
            }
            JSONArray a = new JSONArray(out.toString("UTF-8"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                String lrc = o.isNull("syncedLyrics") ? "" : o.optString("syncedLyrics");
                if (lrc.isEmpty() || seconds > 0 && Math.abs(o.optDouble("duration") - seconds) > 4) continue;
                List<Line> parsed = new ArrayList<>();
                for (String row : lrc.split("\n")) {
                    int end = row.indexOf(']'), colon = row.indexOf(':');
                    if (!row.startsWith("[") || colon < 0 || end < colon) continue;
                    try {
                        long at = Long.parseLong(row.substring(1, colon)) * 60000
                                + (long) (Double.parseDouble(row.substring(colon + 1, end)) * 1000);
                        parsed.add(new Line(at, row.substring(end + 1).trim()));
                    } catch (NumberFormatException ignored) { }
                }
                main.post(() -> { if (key.equals(song)) lines = parsed; });
                return;
            }
        } catch (Exception e) {
            android.util.Log.w("DynamicIsland", "no lyrics", e);
        }
    }

    private static long position() {
        PlaybackState s = player == null ? null : player.getPlaybackState();
        if (s == null) return 0;
        long p = s.getPosition();
        if (s.getState() == PlaybackState.STATE_PLAYING) {
            p += (long) ((SystemClock.elapsedRealtime() - s.getLastPositionUpdateTime()) * s.getPlaybackSpeed());
        }
        return p;
    }

    /** Draws the previous and current line, centred on x; the current one fills word by word. */
    public static void draw(Canvas c, float x, float y, float size, float alpha, float maxWidth) {
        List<Line> l = lines;
        long pos = position();
        int i = -1;
        while (i + 1 < l.size() && l.get(i + 1).at <= pos) i++;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setShadowLayer(size / 3, 0, 1, Color.BLACK);
        if (i > 0) line(c, p, l.get(i - 1).text, x, y, size * .92f, maxWidth, (int) (130 * alpha), 1f);
        if (i >= 0) {
            long end = i + 1 < l.size() ? l.get(i + 1).at : l.get(i).at + 4000;
            float done = (pos - l.get(i).at) / Math.max(1f, Math.min(end - l.get(i).at, 6000) * .85f);
            line(c, p, l.get(i).text, x, y + size * 1.35f, size, maxWidth, (int) (255 * alpha), done);
        }
    }

    private static void line(Canvas c, Paint p, String text, float x, float y, float size, float maxWidth, int alpha, float done) {
        p.setTextSize(size);
        float width = p.measureText(text);
        if (width > maxWidth) { p.setTextSize(size * maxWidth / width); width = maxWidth; }
        String[] words = text.split(" ");
        int shown = (int) Math.ceil(Math.min(1f, Math.max(0f, done)) * words.length);
        float at = x - width / 2;
        for (int i = 0; i < words.length; i++) {
            boolean current = done < 1f && i == shown - 1;
            p.setColor(current ? 0xFFD9B8FF : Color.WHITE);
            p.setAlpha(i < shown ? alpha : alpha / 3);
            c.drawText(words[i], at, y, p);
            at += p.measureText(words[i] + " ");
        }
    }

    private static final class Floating extends View {
        private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
        Floating(Context c) { super(c); }
        @Override protected void onDraw(Canvas c) {
            float d = getResources().getDisplayMetrics().density;
            float size = prefs().getInt("lyrics_size", 15) * d;
            if (prefs().getBoolean("lyrics_particles", true)) {
                long t = SystemClock.uptimeMillis();
                dot.setColor(Color.WHITE);
                for (int i = 0; i < 14; i++) {
                    float f = ((t + i * 377L) % 2600) / 2600f;
                    dot.setAlpha((int) (150 * (1 - f)));
                    float side = i % 2 == 0 ? 1 : -1;
                    c.drawCircle(getWidth() / 2f + side * (12 + f * 130 + i * 3) * d,
                            (8 + (i * 7) % 30) * d - f * 6 * d, 1.3f * d, dot);
                }
            }
            Lyrics.draw(c, getWidth() / 2f, size * 1.2f, size, 1f, getWidth() - 32 * d);
            if (playing()) postInvalidateDelayed(50);
        }
    }

    private static void show() {
        if (view != null) { view.invalidate(); return; }
        float d = ctx.getResources().getDisplayMetrics().density;
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(-1, (int) (80 * d),
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP;
        lp.y = (int) (prefs().getInt("lyrics_y", 36) * d);
        lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        lp.setFitInsetsTypes(0);
        view = new Floating(ctx);
        ctx.getSystemService(WindowManager.class).addView(view, lp);
    }

    private static void hide() {
        if (view == null) return;
        ctx.getSystemService(WindowManager.class).removeViewImmediate(view);
        view = null;
    }
}
