package dev.android.dynamicisland.app;

import android.app.Activity;
import android.content.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.*;
import dev.android.dynamicisland.settings.ModuleSettings;

public final class MainActivity extends Activity {
    private SharedPreferences store;
    private LinearLayout page, card;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        store = ModuleSettings.openStore(this);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(24), dp(16), dp(32));
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF0B0B0F);
        scroll.setFitsSystemWindows(true);
        scroll.addView(page);
        setContentView(scroll);
        TextView title = text("Dynamic Island", 30);
        page.addView(title);
        head("Setup");
        open("1. Turn on the island (Accessibility)", Settings.ACTION_ACCESSIBILITY_SETTINGS);
        open("2. Allow music access", Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
        head("Island position and size");
        slide("pill_x_dp", "Left / right", -150, 150, 0);
        slide("pill_y_dp", "Up / down", -20, 80, 0);
        slide("pill_h_pct", "Height % (0 = auto)", 0, 160, 0);
        slide("pill_min_w_dp", "Minimum width (0 = auto)", 0, 200, 0);
        slide("pill_max_w_dp", "Maximum width (0 = auto)", 0, 360, 0);
        head("Behaviour");
        slide("auto_collapse_s", "Close open card after (seconds)", 0, 30, 5);
        slide("paused_timeout_s", "Hide paused music after (seconds)", 0, 300, 60);
        flag("swipe_up_hides", "Swipe up to hide", true);
        flag("swipe_down_opens", "Swipe down to open", true);
        flag("haptics", "Vibration feedback", true);
        flag("always_visible_island", "Always show the island", false);
        flag("notch_style", "Notch style", false);
        flag("i_mode", "iPhone-style mode", false);
        flag("show_in_landscape", "Show in landscape", false);
        head("Music and lyrics");
        flag("visualizer", "Moving waveform", true);
        flag("lyrics", "Lyrics (sends song and artist to lrclib.net)", true);
        flag("lyrics_float", "Float lyrics under the camera", false);
        flag("lyrics_particles", "Lyric particles", true);
        slide("lyrics_size", "Lyric text size", 11, 22, 15);
        slide("lyrics_y", "Lyric height on screen", 20, 120, 36);
        head("Island events");
        flag("event_charging", "Charging", true);
        flag("event_ringer", "Silent / vibrate", true);
        flag("event_bluetooth", "Bluetooth", true);
        flag("event_headset", "Headphones", true);
        flag("event_toggles", "Quick setting changes", true);
        flag("torch_pill", "Flashlight", true);
        head("Battery saving");
        flag("low_performance_mode", "Maximum saver (reduces effects)", false);
        flag("perf_limit_frame_rate", "Limit frame rate", false);
        flag("perf_static_waveform", "Still waveform", false);
        flag("perf_still_music", "Still music effects", false);
        flag("perf_still_icons", "Still icons", false);
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private TextView text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(0xFFF2F2F7);
        t.setPadding(0, dp(10), 0, dp(6));
        return t;
    }

    private void head(String s) {
        TextView t = text(s, 14);
        t.setTextColor(0xFFB99CFF);
        t.setPadding(dp(8), dp(20), 0, dp(8));
        page.addView(t);
        card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(8), dp(18), dp(10));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF1C1C24);
        bg.setCornerRadius(dp(24));
        card.setBackground(bg);
        page.addView(card);
    }

    private void open(String label, String action) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setOnClickListener(v -> startActivity(new Intent(action)));
        card.addView(b);
    }

    private void flag(String key, String label, boolean def) {
        Switch s = new Switch(this);
        s.setText(label);
        s.setTextColor(0xFFF2F2F7);
        s.setPadding(0, dp(10), 0, dp(10));
        s.setChecked(store.getBoolean(key, def));
        s.setOnCheckedChangeListener((v, on) -> store.edit().putBoolean(key, on).apply());
        card.addView(s);
    }

    private void slide(String key, String label, int min, int max, int def) {
        int now = store.getInt(key, def);
        TextView t = text(label + ":  " + now, 15);
        SeekBar bar = new SeekBar(this);
        bar.setMin(min);
        bar.setMax(max);
        bar.setProgress(now);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int v, boolean user) {
                if (!user) return;
                t.setText(label + ":  " + v);
                store.edit().putInt(key, v).apply();
            }
            @Override public void onStartTrackingTouch(SeekBar b) {}
            @Override public void onStopTrackingTouch(SeekBar b) {}
        });
        card.addView(t);
        card.addView(bar);
    }
}
