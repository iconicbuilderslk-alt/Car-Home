package com.carhome.launcher;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Standby clock: a big, calm clock with the song playing. Tap anywhere to go back. */
public class StandbyActivity extends Activity implements MediaState.Listener, Weather.Listener {

    private Palette p;
    private TextView time;
    private TextView ampm;
    private TextView date;
    private TextView song;
    private TextView weather;
    private ImageView weatherIcon;
    private ImageView play;

    private final BroadcastReceiver tick = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateClock();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.init(this);
        p = Palette.get(this);
        Ui.applyWindow(this, p);
        WindowInsetsController ic = getWindow().getInsetsController();
        if (ic != null) {
            ic.hide(WindowInsets.Type.systemBars());
            ic.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        }

        LinearLayout root = Ui.col(this);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(0x73000000);
        String style = Prefs.get(this, Prefs.CLOCK);
        if ("analog".equals(style)) {
            root.addView(new AnalogClockView(this, p), Ui.lpDp(300, 300));
        } else {
            LinearLayout row = Ui.row(this);
            row.setGravity(Gravity.BOTTOM);
            time = Ui.text(this, "", 150, p.text, false);
            time.setTypeface(Ui.clockFace(style));
            time.setIncludeFontPadding(false);
            ampm = Ui.text(this, "", 34, p.accent, true);
            row.addView(time);
            row.addView(ampm, Ui.margins(Ui.lp(-2, -2), 12, 0, 0, 24));
            root.addView(row);
        }
        date = Ui.text(this, "", 26, p.sub, false);
        root.addView(date, Ui.margins(Ui.lp(-2, -2), 0, 14, 0, 0));

        LinearLayout w = Ui.row(this);
        weatherIcon = new ImageView(this);
        w.addView(weatherIcon, Ui.lpDp(30, 30));
        weather = Ui.text(this, "", 22, p.text, true);
        w.addView(weather, Ui.margins(Ui.lp(-2, -2), 10, 0, 0, 0));
        root.addView(w, Ui.margins(Ui.lp(-2, -2), 0, 18, 0, 0));

        LinearLayout m = Ui.row(this);
        m.setPadding(Ui.dp(18), Ui.dp(6), Ui.dp(8), Ui.dp(6));
        Ui.bg(m, Ui.round(p.panel, 30));
        song = Ui.oneLine(Ui.text(this, "", 18, p.text, false));
        m.addView(song, new LinearLayout.LayoutParams(0, -2, 1f));
        play = Ui.iconButton(this, p, R.drawable.ic_play, p.accent, p.onAccent, 52, true, L.t("Play or pause"),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        MediaControl.playPause(StandbyActivity.this);
                    }
                });
        m.addView(play, Ui.margins(Ui.lpDp(52, 52), 12, 0, 0, 0));
        root.addView(m, Ui.margins(Ui.lpDp(520, -2), 0, 30, 0, 0));

        root.addView(Ui.text(this, L.t("Tap anywhere to go back"), 15, p.sub, false), Ui.margins(Ui.lp(-2, -2), 0, 26, 0, 0));
        root.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        setContentView(Ui.frame(this, root, p));
    }

    @Override
    protected void onResume() {
        super.onResume();
        DrivingOverlay.enterApp(this);
        IntentFilter f = new IntentFilter(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        registerReceiver(tick, f);
        MediaState.add(this);
        Weather.add(this);
        Weather.refresh(this);
        updateClock();
        onMediaChanged();
        onWeather();
    }

    @Override
    protected void onPause() {
        try {
            unregisterReceiver(tick);
        } catch (Exception ignored) {
        }
        MediaState.remove(this);
        Weather.remove(this);
        DrivingOverlay.leaveApp(this);
        super.onPause();
    }

    private void updateClock() {
        Date now = new Date();
        Locale loc = Locale.getDefault();
        boolean h24 = android.text.format.DateFormat.is24HourFormat(this);
        if (time != null) {
            time.setText(new SimpleDateFormat(h24 ? "HH:mm" : "h:mm", loc).format(now));
            ampm.setText(h24 ? "" : new SimpleDateFormat("a", loc).format(now));
        }
        date.setText(new SimpleDateFormat("EEEE, d MMMM", loc).format(now));
    }

    @Override
    public void onMediaChanged() {
        boolean has = MediaState.active && MediaState.title != null;
        song.setText(has ? "♪  " + MediaState.title + (MediaState.artist != null ? "  ·  " + MediaState.artist : "")
                : L.t("Nothing playing"));
        play.setImageResource(MediaState.playing ? R.drawable.ic_pause : R.drawable.ic_play);
    }

    @Override
    public void onWeather() {
        boolean show = Prefs.on(this, Prefs.WEATHER) && Weather.ready();
        weather.setText(show ? Weather.text() : "");
        weatherIcon.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) {
            weatherIcon.setImageResource(Weather.icon());
            weatherIcon.setColorFilter(p.text);
        }
    }
}
