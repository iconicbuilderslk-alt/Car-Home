package com.carhome.launcher;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** The car home screen. Draws Theme 1 (Tiles) or Theme 2 (Centre), coloured from the wallpaper. */
public class HomeActivity extends Activity {

    public static final String EXTRA_SLOT = "slot";

    private Palette p;
    private int builtStamp = -1;
    private int builtApps = -1;
    private boolean builtNight;
    private boolean resumed;
    private boolean lastPlaying;
    private TextView time;
    private TextView ampm;
    private TextView date;

    private final BroadcastReceiver clock = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (Palette.isNight() != builtNight) {
                build();
            } else {
                updateClock();
            }
        }
    };

    /** Opens full screen by itself when music starts, if the user chose that. */
    private final MediaState.Listener autoFull = new MediaState.Listener() {
        @Override
        public void onMediaChanged() {
            boolean now = MediaState.playing;
            if (resumed && now && !lastPlaying && "full".equals(Prefs.get(HomeActivity.this, Prefs.MEDIA))) {
                openFull();
            }
            lastPlaying = now;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.init(this);
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, new OnBackInvokedCallback() {
                        @Override
                        public void onBackInvoked() {
                            // Home screen: Back does nothing.
                        }
                    });
        }
        if (!Prefs.defaultsDone(this)) {
            final Context app = getApplicationContext();
            new Thread(new Runnable() {
                @Override
                public void run() {
                    List<AppInfo> apps = AppRepository.getApps(app);
                    Prefs.assignDefaults(app, apps);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (!isFinishing()) build();
                        }
                    });
                }
            }, "carhome-defaults").start();
        }
        build();
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        DrivingOverlay.enterApp(this);
        if (Prefs.stamp(this) != builtStamp || AppRepository.version != builtApps || Palette.isNight() != builtNight) {
            build();
        }
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        registerReceiver(clock, f);
        updateClock();
        lastPlaying = MediaState.playing;
        MediaState.add(autoFull);
    }

    @Override
    protected void onPause() {
        resumed = false;
        try {
            unregisterReceiver(clock);
        } catch (Exception ignored) {
        }
        MediaState.remove(autoFull);
        DrivingOverlay.leaveApp(this);
        super.onPause();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        // Home screen: Back does nothing (older Android versions).
    }

    // ------------------------------------------------------------------ building the screen

    private void build() {
        Ui.init(this);
        p = Palette.get(this);
        Ui.applyWindow(this, p);
        builtStamp = Prefs.stamp(this);
        builtApps = AppRepository.version;
        builtNight = Palette.isNight();
        View content = "centre".equals(Prefs.get(this, Prefs.THEME)) ? buildCentre() : buildTiles();
        setContentView(Ui.frame(this, content, p.bg));
        updateClock();
    }

    /** Theme 1: big tiles, media panel on the driver side. */
    private View buildTiles() {
        LinearLayout root = Ui.col(this);
        root.setPadding(Ui.dp(16), Ui.dp(12), Ui.dp(16), Ui.dp(16));
        root.addView(header(false), Ui.lp(-1, Ui.dp(52)));

        final boolean right = !"left".equals(Prefs.get(this, Prefs.SIDE));
        int n = Prefs.slotCount(this);
        View grid = slotGrid(0, n, n / 2, 2, false);
        MediaPanel panel = new MediaPanel(this, p, MediaPanel.PANEL, right, new MediaPanel.SimpleHost() {
            @Override
            public void onExpand() {
                openFull();
            }

            @Override
            public void onSwap() {
                Prefs.set(HomeActivity.this, Prefs.SIDE, right ? "left" : "right");
                build();
            }
        });
        LinearLayout mid = Ui.row(this);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(0, -1, 1f);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(Ui.dp(280), -1);
        if (right) {
            plp.leftMargin = Ui.dp(12);
            mid.addView(grid, glp);
            mid.addView(panel.view, plp);
        } else {
            plp.rightMargin = Ui.dp(12);
            mid.addView(panel.view, plp);
            mid.addView(grid, glp);
        }
        root.addView(mid, Ui.margins(new LinearLayout.LayoutParams(-1, 0, 1f), 0, 10, 0, 0));
        return root;
    }

    /** Theme 2: music in the middle, shortcut apps in the corners. */
    private View buildCentre() {
        LinearLayout root = Ui.col(this);
        root.setPadding(Ui.dp(16), Ui.dp(10), Ui.dp(16), Ui.dp(14));
        root.addView(header(true), Ui.lp(-1, Ui.dp(52)));

        int n = Prefs.slotCount(this);
        int per = n / 2;
        int cols = per >= 4 ? 2 : 1;
        int rows = per / cols;
        float sideW = cols == 2 ? 236 : 132;
        MediaPanel panel = new MediaPanel(this, p, MediaPanel.CENTRE, false, new MediaPanel.SimpleHost() {
            @Override
            public void onExpand() {
                openFull();
            }
        });
        LinearLayout mid = Ui.row(this);
        mid.addView(slotGrid(0, per, cols, rows, true), Ui.lpDp(sideW, -1));
        mid.addView(panel.view, Ui.margins(new LinearLayout.LayoutParams(0, -1, 1f), 14, 0, 14, 0));
        mid.addView(slotGrid(per, per, cols, rows, true), Ui.lpDp(sideW, -1));
        root.addView(mid, Ui.margins(new LinearLayout.LayoutParams(-1, 0, 1f), 0, 8, 0, 12));

        LinearLayout bar = Ui.row(this);
        bar.setPadding(Ui.dp(7), 0, Ui.dp(7), 0);
        Ui.bg(bar, Ui.round(p.panel, 29));
        bar.addView(Ui.pill(this, p, R.drawable.ic_apps, "All apps", p.panel2, p.text, 44, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openDrawer();
            }
        }));
        bar.addView(Ui.pill(this, p, R.drawable.ic_edit, "Edit apps", p.panel2, p.text, 44, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                editSlot(-1);
            }
        }), Ui.margins(Ui.lpDp(-2, 44), 8, 0, 0, 0));
        TextView hint = Ui.oneLine(Ui.text(this, "Every corner app is yours to choose · hold one to change it", 14, p.sub, false));
        hint.setGravity(Gravity.CENTER);
        bar.addView(hint, new LinearLayout.LayoutParams(0, -2, 1f));
        bar.addView(Ui.iconButton(this, p, R.drawable.ic_vol_down, p.panel2, p.text, 44, true, "Volume down",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        MediaControl.volume(HomeActivity.this, false);
                    }
                }));
        bar.addView(Ui.iconButton(this, p, R.drawable.ic_vol_up, p.panel2, p.text, 44, true, "Volume up",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        MediaControl.volume(HomeActivity.this, true);
                    }
                }), Ui.margins(Ui.lpDp(44, 44), 8, 0, 0, 0));
        root.addView(bar, Ui.lp(-1, Ui.dp(58)));
        return root;
    }

    private View header(boolean centred) {
        LinearLayout h = Ui.row(this);
        time = Ui.text(this, "", 32, p.text, true);
        ampm = Ui.text(this, "", 15, p.accent, true);
        date = Ui.oneLine(Ui.text(this, "", 16, p.sub, false));
        ImageView settings = Ui.iconButton(this, p, R.drawable.ic_settings, p.panel, p.text, 48, centred, "Settings",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(HomeActivity.this, SettingsActivity.class));
                    }
                });
        if (centred) {
            h.addView(date, new LinearLayout.LayoutParams(0, -2, 1f));
            LinearLayout mid = Ui.row(this);
            mid.addView(time);
            mid.addView(ampm, Ui.margins(Ui.lp(-2, -2), 6, 0, 0, 0));
            h.addView(mid);
            LinearLayout right = Ui.row(this);
            right.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
            right.addView(settings);
            h.addView(right, new LinearLayout.LayoutParams(0, -2, 1f));
        } else {
            time.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 34 * Prefs.textScale(this));
            h.addView(time);
            h.addView(ampm, Ui.margins(Ui.lp(-2, -2), 6, 0, 0, 0));
            h.addView(date, Ui.margins(new LinearLayout.LayoutParams(0, -2, 1f), 16, 0, 12, 0));
            h.addView(Ui.pill(this, p, R.drawable.ic_apps, "All apps", p.panel, p.text, 48, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openDrawer();
                }
            }));
            h.addView(Ui.iconButton(this, p, R.drawable.ic_edit, p.panel, p.text, 48, false, "Edit shortcuts",
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            editSlot(-1);
                        }
                    }), Ui.margins(Ui.lpDp(48, 48), 10, 0, 0, 0));
            h.addView(settings, Ui.margins(Ui.lpDp(48, 48), 10, 0, 0, 0));
        }
        return h;
    }

    private void updateClock() {
        if (time == null) return;
        Date now = new Date();
        Locale loc = Locale.getDefault();
        boolean h24 = android.text.format.DateFormat.is24HourFormat(this);
        time.setText(new SimpleDateFormat(h24 ? "HH:mm" : "h:mm", loc).format(now));
        ampm.setText(h24 ? "" : new SimpleDateFormat("a", loc).format(now));
        date.setText(new SimpleDateFormat("EEEE, d MMMM", loc).format(now));
    }

    // ------------------------------------------------------------------ shortcut slots

    private View slotGrid(int from, int count, int cols, int rows, boolean round) {
        LinearLayout g = Ui.col(this);
        int i = from;
        for (int r = 0; r < rows; r++) {
            LinearLayout row = Ui.row(this);
            for (int k = 0; k < cols; k++) {
                View t = i < from + count ? tile(i, round) : new View(this);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
                if (k > 0) lp.leftMargin = Ui.dp(12);
                row.addView(t, lp);
                i++;
            }
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, 0, 1f);
            if (r > 0) rlp.topMargin = Ui.dp(12);
            g.addView(row, rlp);
        }
        return g;
    }

    private View tile(final int slot, boolean round) {
        final String key = Prefs.slot(this, slot);
        boolean all = Prefs.ALL_APPS.equals(key);
        String label = all ? "All Apps" : AppRepository.labelOf(this, key);
        float radius = 26;
        LinearLayout t = Ui.col(this);
        t.setPadding(Ui.dp(14), Ui.dp(14), Ui.dp(14), Ui.dp(14));
        t.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                editSlot(slot);
                return true;
            }
        });

        if (label == null) {
            // Empty slot (or the app was uninstalled)
            t.setGravity(Gravity.CENTER);
            Ui.bg(t, Ui.pressable(Ui.dashed(p.line, radius), Ui.round(p.pressed, radius),
                    Ui.round(p.panel, radius, p.accent, 3)));
            ImageView plus = Ui.icon(this, R.drawable.ic_add, p.accent);
            plus.setPadding(Ui.dp(17), Ui.dp(17), Ui.dp(17), Ui.dp(17));
            Ui.bg(plus, Ui.oval(p.panel));
            t.addView(plus, Ui.lpDp(64, 64));
            TextView add = Ui.text(this, "Add your app", 17, p.text, true);
            add.setGravity(Gravity.CENTER);
            t.addView(add, Ui.margins(Ui.lp(-2, -2), 0, 12, 0, 0));
            t.addView(Ui.text(this, "Tap to choose", 13, p.sub, false), Ui.margins(Ui.lp(-2, -2), 0, 4, 0, 0));
            t.setContentDescription("Add your app");
            Ui.clickable(t, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    editSlot(slot);
                }
            });
            return t;
        }

        ImageView icon;
        if (all) {
            icon = Ui.icon(this, R.drawable.ic_apps, p.accent);
            icon.setPadding(Ui.dp(17), Ui.dp(17), Ui.dp(17), Ui.dp(17));
            Ui.bg(icon, round ? Ui.oval(p.panel2) : Ui.round(p.panel2, 22));
        } else {
            icon = new ImageView(this);
            Drawable d = AppRepository.iconOf(this, key);
            if (d != null) icon.setImageDrawable(d);
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        }
        Ui.bg(t, Ui.pressable(Ui.round(p.panel, radius, p.line, 1), Ui.round(p.pressed, radius),
                Ui.round(p.panel, radius, p.accent, 3)));
        TextView name = Ui.text(this, label, round ? 16 : 22, p.text, true);
        name.setMaxLines(2);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        if (round) {
            t.setGravity(Gravity.CENTER);
            name.setGravity(Gravity.CENTER);
            t.addView(icon, Ui.lpDp(64, 64));
            t.addView(name, Ui.margins(Ui.lp(-1, -2), 0, 10, 0, 0));
        } else {
            t.setPadding(Ui.dp(16), Ui.dp(18), Ui.dp(16), Ui.dp(16));
            t.addView(icon, Ui.lpDp(68, 68));
            t.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1f));
            t.addView(name, Ui.lp(-1, -2));
            String sub = subtitle(key, label);
            if (sub.length() > 0) {
                t.addView(Ui.oneLine(Ui.text(this, sub, 14, p.sub, false)), Ui.margins(Ui.lp(-1, -2), 0, 4, 0, 0));
            }
        }
        t.setContentDescription("Open " + label);
        Ui.clickable(t, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSlot(key);
            }
        });
        return t;
    }

    /** A short grey line under the app name, e.g. "Navigation". */
    private String subtitle(String key, String label) {
        if (Prefs.ALL_APPS.equals(key)) return "Every app";
        ComponentName cn = AppRepository.component(key);
        String pkg = cn == null ? "" : cn.getPackageName();
        String l = label.toLowerCase(Locale.US);
        if (AppRepository.isNav(pkg)) return "Navigation";
        if (l.contains("connect") || l.contains("zlink") || l.contains("android auto") || l.contains("carplay")) return "Android Auto";
        if (pkg.equals("com.google.android.youtube")) return "Videos & songs";
        if (l.contains("radio") || l.contains(" fm")) return "Live radio";
        if (l.contains("music") || l.contains("spotify")) return "Music";
        if (l.contains("video") || l.contains("player")) return "Videos";
        return "";
    }

    private void openSlot(String key) {
        if (Prefs.ALL_APPS.equals(key)) {
            openDrawer();
            return;
        }
        ComponentName cn = AppRepository.component(key);
        if (cn != null && AppRepository.launch(this, cn) && AppRepository.isNav(cn.getPackageName())) {
            DrivingOverlay.afterMapLaunch();
        }
    }

    private void editSlot(int slot) {
        Intent i = new Intent(this, EditShortcutsActivity.class);
        i.putExtra(EXTRA_SLOT, slot);
        startActivity(i);
    }

    private void openDrawer() {
        startActivity(new Intent(this, AppDrawerActivity.class));
    }

    private void openFull() {
        startActivity(new Intent(this, MediaActivity.class));
    }
}
