package com.carhome.launcher;

import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Quick controls: a sheet that drops from the top of the home screen with brightness, volume
 * and eight big tiles. Opened from the header button or by swiping down from the top edge.
 */
public final class QuickPanel {

    public interface Host {
        void onQuickClosed(boolean changed);
    }

    private final Activity a;
    private final Palette p;
    private final Host host;
    private final int startStamp;
    public final FrameLayout view;
    private LinearLayout tiles;

    public QuickPanel(Activity activity, Palette palette, Host h) {
        a = activity;
        p = palette;
        host = h;
        startStamp = Prefs.stamp(a);
        view = new FrameLayout(a);
        view.setBackgroundColor(0x99000000);
        view.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                close();
            }
        });

        LinearLayout sheet = Ui.col(a);
        sheet.setPadding(Ui.dp(22), Ui.dp(16), Ui.dp(22), Ui.dp(18));
        Ui.bg(sheet, Ui.round(Ui.blend(p.bg, p.panel2, 0.5f) | 0xFF000000, 28, p.line, 1));
        sheet.setClickable(true); // taps on the sheet don't close it
        sheet.setOnTouchListener(new SwipeUp());

        LinearLayout head = Ui.row(a);
        head.addView(Ui.text(a, "Quick controls", 20, p.text, true), new LinearLayout.LayoutParams(0, -2, 1f));
        head.addView(Ui.iconButton(a, p, R.drawable.ic_close, p.panel, p.text, 44, true, L.t("Close"),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        close();
                    }
                }));
        sheet.addView(head, Ui.lp(-1, -2));

        LinearLayout sliders = Ui.row(a);
        sliders.addView(brightness(), new LinearLayout.LayoutParams(0, Ui.dp(64), 1f));
        sliders.addView(volume(), Ui.margins(new LinearLayout.LayoutParams(0, Ui.dp(64), 1f), 12, 0, 0, 0));
        sheet.addView(sliders, Ui.margins(Ui.lp(-1, -2), 0, 12, 0, 0));

        tiles = Ui.col(a);
        sheet.addView(tiles, Ui.margins(Ui.lp(-1, -2), 0, 12, 0, 0));
        fillTiles();

        View handle = new View(a);
        Ui.bg(handle, Ui.round(p.line, 3));
        LinearLayout.LayoutParams hl = Ui.lpDp(60, 5);
        hl.gravity = Gravity.CENTER_HORIZONTAL;
        hl.topMargin = Ui.dp(12);
        sheet.addView(handle, hl);

        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(-1, -2, Gravity.TOP);
        slp.setMargins(Ui.dp(16), Ui.dp(8), Ui.dp(16), 0);
        view.addView(sheet, slp);
        sheet.setTranslationY(-Ui.dp(400));
        sheet.animate().translationY(0).setDuration(220).start();
    }

    public void close() {
        if (view.getParent() != null) ((android.view.ViewGroup) view.getParent()).removeView(view);
        host.onQuickClosed(Prefs.stamp(a) != startStamp);
    }

    // ------------------------------------------------------------------ sliders

    private View brightness() {
        final boolean can = Settings.System.canWrite(a);
        int now = 128;
        try {
            now = Settings.System.getInt(a.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS);
        } catch (Exception ignored) {
        }
        return slider(R.drawable.ic_brightness, "Brightness", 255, now, new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int v, boolean user) {
                if (!user) return;
                int value = Math.max(8, v);
                if (can) {
                    try {
                        Settings.System.putInt(a.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE,
                                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                        Settings.System.putInt(a.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, value);
                    } catch (Exception ignored) {
                    }
                }
                // This screen changes at once even without the permission
                WindowManager.LayoutParams lp = a.getWindow().getAttributes();
                lp.screenBrightness = value / 255f;
                a.getWindow().setAttributes(lp);
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
                if (!can) {
                    Toast.makeText(a, L.t("Allow “Modify system settings” so brightness stays for every app"),
                            Toast.LENGTH_LONG).show();
                    a.startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                            Uri.parse("package:" + a.getPackageName())));
                }
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
            }
        });
    }

    private View volume() {
        final AudioManager am = (AudioManager) a.getSystemService(Context.AUDIO_SERVICE);
        int max = am == null ? 15 : am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        int now = am == null ? 7 : am.getStreamVolume(AudioManager.STREAM_MUSIC);
        return slider(R.drawable.ic_vol_up, "Volume", max, now, new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int v, boolean user) {
                if (user && am != null) {
                    try {
                        am.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0);
                    } catch (SecurityException ignored) {
                        // Do Not Disturb can block this
                    }
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
            }
        });
    }

    private View slider(int icon, String label, int max, int value, SeekBar.OnSeekBarChangeListener l) {
        LinearLayout r = Ui.row(a);
        r.setPadding(Ui.dp(16), 0, Ui.dp(10), 0);
        Ui.bg(r, Ui.round(p.panel, 20, p.line, 1));
        r.addView(Ui.icon(a, icon, p.accent), Ui.lpDp(28, 28));
        r.setContentDescription(L.t(label));
        SeekBar s = new SeekBar(a);
        s.setMax(max);
        s.setProgress(value);
        s.setProgressTintList(android.content.res.ColorStateList.valueOf(p.accent));
        s.setThumbTintList(android.content.res.ColorStateList.valueOf(p.text));
        s.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(p.line));
        s.setMinimumHeight(Ui.dp(48));
        s.setOnSeekBarChangeListener(l);
        r.addView(s, Ui.margins(new LinearLayout.LayoutParams(0, Ui.dp(48), 1f), 6, 0, 0, 0));
        return r;
    }

    // ------------------------------------------------------------------ tiles

    private void fillTiles() {
        tiles.removeAllViews();
        boolean wifi = false;
        try {
            WifiManager wm = (WifiManager) a.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            wifi = wm != null && wm.isWifiEnabled();
        } catch (Exception ignored) {
        }
        boolean bt = false;
        try {
            BluetoothManager bm = (BluetoothManager) a.getSystemService(Context.BLUETOOTH_SERVICE);
            BluetoothAdapter ad = bm == null ? null : bm.getAdapter();
            bt = ad != null && ad.isEnabled();
        } catch (Exception ignored) {
        }
        LinearLayout row1 = Ui.row(a);
        add(row1, 0, R.drawable.ic_wifi, "Wi-Fi", wifi ? "On" : "Off", wifi, new Runnable() {
            @Override
            public void run() {
                open(new Intent(android.os.Build.VERSION.SDK_INT >= 29 ? Settings.Panel.ACTION_WIFI
                        : Settings.ACTION_WIFI_SETTINGS));
            }
        });
        add(row1, 1, R.drawable.ic_bt, "Bluetooth", bt ? "On" : "Off", bt, new Runnable() {
            @Override
            public void run() {
                open(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
            }
        });
        add(row1, 2, R.drawable.ic_hotspot, "Hotspot", "Open settings", false, new Runnable() {
            @Override
            public void run() {
                Intent tether = new Intent(Intent.ACTION_MAIN).setComponent(
                        new ComponentName("com.android.settings", "com.android.settings.TetherSettings"));
                if (!tryOpen(tether)) open(new Intent(Settings.ACTION_WIRELESS_SETTINGS));
            }
        });
        add(row1, 3, R.drawable.ic_clock, "Standby clock", "Show now", false, new Runnable() {
            @Override
            public void run() {
                close();
                a.startActivity(new Intent(a, StandbyActivity.class));
            }
        });
        tiles.addView(row1, Ui.lp(-1, Ui.dp(82)));

        LinearLayout row2 = Ui.row(a);
        final boolean dim = Prefs.on(a, Prefs.DIM);
        add(row2, 0, R.drawable.ic_moon, "Night dim", dim ? "On" : "Off", dim, new Runnable() {
            @Override
            public void run() {
                Prefs.set(a, Prefs.DIM, !dim);
                fillTiles();
            }
        });
        final boolean lock = Prefs.on(a, Prefs.VLOCK);
        add(row2, 1, R.drawable.ic_lock, "Video lock", lock ? "On" : "Off", lock, new Runnable() {
            @Override
            public void run() {
                if (!lock && (!Speed.allowed(a) || !DrivingOverlay.canShow(a))) {
                    Toast.makeText(a, L.t("Video lock needs Location and “Display over other apps”"),
                            Toast.LENGTH_LONG).show();
                    close();
                    a.startActivity(new Intent(a, SetupActivity.class).putExtra(SetupActivity.EXTRA_FROM_SETTINGS, true));
                    Prefs.set(a, Prefs.VLOCK, true);
                    return;
                }
                Prefs.set(a, Prefs.VLOCK, !lock);
                VideoLock.sync(a);
                fillTiles();
            }
        });
        final boolean alert = Prefs.on(a, Prefs.ALERT);
        add(row2, 2, R.drawable.ic_speed, "Speed alert",
                alert ? L.t("Over") + " " + Prefs.number(a, Prefs.LIMIT, 100) + " km/h" : L.t("Off"), alert, new Runnable() {
                    @Override
                    public void run() {
                        Prefs.set(a, Prefs.ALERT, !alert);
                        fillTiles();
                    }
                });
        add(row2, 3, R.drawable.ic_settings, "All settings", "Android settings", false, new Runnable() {
            @Override
            public void run() {
                open(new Intent(Settings.ACTION_SETTINGS));
            }
        });
        tiles.addView(row2, Ui.margins(Ui.lp(-1, Ui.dp(82)), 0, 10, 0, 0));
    }

    private void add(LinearLayout row, int index, int icon, String name, String state, boolean on, final Runnable go) {
        LinearLayout t = Ui.row(a);
        t.setPadding(Ui.dp(14), 0, Ui.dp(10), 0);
        Ui.bg(t, Ui.pressable(Ui.round(on ? p.accent : p.panel, 20, on ? p.accent : p.line, 1),
                Ui.round(p.pressed, 20), Ui.round(p.panel, 20, p.accent, 3)));
        int fg = on ? p.onAccent : p.text;
        ImageView ic = Ui.icon(a, icon, on ? p.onAccent : p.accent);
        t.addView(ic, Ui.lpDp(30, 30));
        LinearLayout words = Ui.col(a);
        words.addView(Ui.oneLine(Ui.text(a, name, 15, fg, true)));
        TextView st = Ui.oneLine(Ui.text(a, state, 12, on ? Ui.alpha(p.onAccent, 0xCC) : p.sub, false));
        words.addView(st, Ui.margins(Ui.lp(-2, -2), 0, 2, 0, 0));
        t.addView(words, Ui.margins(new LinearLayout.LayoutParams(0, -2, 1f), 10, 0, 0, 0));
        t.setContentDescription(L.t(name) + ", " + L.t(state));
        Ui.clickable(t, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                go.run();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
        if (index > 0) lp.leftMargin = Ui.dp(10);
        row.addView(t, lp);
    }

    private boolean tryOpen(Intent i) {
        try {
            a.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void open(Intent i) {
        if (!tryOpen(i)) Toast.makeText(a, R.string.cannot_open, Toast.LENGTH_SHORT).show();
    }

    /** Swipe the sheet up to close it. */
    private final class SwipeUp implements View.OnTouchListener {
        private float downY;

        @Override
        public boolean onTouch(View v, MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                downY = e.getRawY();
            } else if (e.getActionMasked() == MotionEvent.ACTION_UP && downY - e.getRawY() > Ui.dp(60)) {
                close();
                return true;
            }
            return false;
        }
    }
}
