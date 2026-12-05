package com.carhome.launcher;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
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
public class HomeActivity extends Activity implements Speed.Listener, Weather.Listener, QuickPanel.Host {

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
    private FrameLayout screen;
    private QuickPanel quick;
    private LinearLayout weatherChip;
    private TextView weatherText;
    private ImageView weatherIcon;
    private LinearLayout speedChip;
    private TextView speedText;
    private LinearLayout remindChip;
    private TextView remindText;
    private boolean speedOn;
    private float swipeY = -1;
    private static boolean setupShown;
    private final Handler idle = new Handler(Looper.getMainLooper());
    private final Runnable standby = new Runnable() {
        @Override
        public void run() {
            if (resumed && quick == null && Prefs.on(HomeActivity.this, Prefs.STANDBY)) {
                startActivity(new Intent(HomeActivity.this, StandbyActivity.class));
            }
        }
    };

    private final BroadcastReceiver clock = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (Palette.isNight() != builtNight) {
                build();
            } else {
                updateClock();
                updateRemind();
                Weather.refresh(HomeActivity.this);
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
        if (!Prefs.on(this, Prefs.SETUP_DONE) && !setupShown) {
            setupShown = true;
            startActivity(new Intent(this, SetupActivity.class));
        }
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
        speedOn = Prefs.on(this, Prefs.SPEEDO) || Prefs.on(this, Prefs.ALERT);
        if (speedOn) {
            Speed.add(this);
            Speed.start(this);
        }
        Weather.add(this);
        Weather.refresh(this);
        onSpeed();
        onWeather();
        updateRemind();
        Reminders.notifyIfDue(this);
        VideoLock.sync(this);
        resetIdle();
    }

    @Override
    protected void onPause() {
        resumed = false;
        try {
            unregisterReceiver(clock);
        } catch (Exception ignored) {
        }
        MediaState.remove(autoFull);
        if (speedOn) {
            Speed.remove(this);
            Speed.stop();
            speedOn = false;
        }
        Weather.remove(this);
        idle.removeCallbacks(standby);
        DrivingOverlay.leaveApp(this);
        super.onPause();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        // Home screen: Back does nothing (older Android versions).
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == Perms.REQUEST_HOME) build(); // the "Set as home" chip goes away
    }

    // ------------------------------------------------------------------ standby, quick controls

    @Override
    public void onUserInteraction() {
        super.onUserInteraction();
        resetIdle();
    }

    private void resetIdle() {
        idle.removeCallbacks(standby);
        if (resumed && Prefs.on(this, Prefs.STANDBY)) {
            idle.postDelayed(standby, Math.max(1, Prefs.number(this, Prefs.IDLE, 3)) * 60000L);
        }
    }

    /** Swipe down from the top edge opens Quick controls. */
    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        if (quick == null) {
            int action = e.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                swipeY = e.getY() < Ui.dp(44) ? e.getY() : -1;
            } else if (action == MotionEvent.ACTION_MOVE && swipeY >= 0 && e.getY() - swipeY > Ui.dp(70)) {
                swipeY = -1;
                MotionEvent cancel = MotionEvent.obtain(e);
                cancel.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(cancel);
                cancel.recycle();
                openQuick();
                return true;
            }
        }
        return super.dispatchTouchEvent(e);
    }

    private void openQuick() {
        if (quick != null || screen == null) return;
        quick = new QuickPanel(this, p, this);
        screen.addView(quick.view, new FrameLayout.LayoutParams(-1, -1));
    }

    @Override
    public void onQuickClosed(boolean changed) {
        quick = null;
        resetIdle();
        if (changed) build();
    }

    // ------------------------------------------------------------------ speed, weather, reminders

    @Override
    public void onSpeed() {
        if (speedChip == null) return;
        boolean show = Prefs.on(this, Prefs.SPEEDO);
        speedChip.setVisibility(show ? View.VISIBLE : View.GONE);
        if (!show) return;
        if (!Speed.allowed(this)) {
            speedText.setText(L.t("Allow location"));
            speedText.setTextColor(p.sub);
            return;
        }
        boolean over = Speed.kmh >= 0 && Prefs.on(this, Prefs.ALERT) && Speed.overLimit(this);
        speedText.setText(Speed.kmh < 0 ? "-- km/h" : Math.round(Speed.kmh) + " km/h");
        speedText.setTextColor(over ? 0xFFFF6B6B : p.text);
    }

    @Override
    public void onWeather() {
        if (weatherChip == null) return;
        boolean show = Prefs.on(this, Prefs.WEATHER) && Weather.ready();
        weatherChip.setVisibility(show ? View.VISIBLE : View.GONE);
        if (!show) return;
        weatherIcon.setImageResource(Weather.icon());
        weatherIcon.setColorFilter(p.accent);
        weatherText.setText(Weather.text());
    }

    private void updateRemind() {
        if (remindChip == null) return;
        String due = Reminders.dueText(this);
        remindChip.setVisibility(due == null ? View.GONE : View.VISIBLE);
        if (due != null) remindText.setText(due);
    }

    /** A small rounded label in the top bar (weather, speed, reminder). */
    private LinearLayout chip(int icon, TextView text, ImageView iconView) {
        LinearLayout c = Ui.row(this);
        c.setPadding(Ui.dp(12), 0, Ui.dp(14), 0);
        Ui.bg(c, Ui.round(p.panel, 22, p.line, 1));
        ImageView ic = iconView != null ? iconView : Ui.icon(this, icon, p.accent);
        if (iconView != null && icon != 0) ic.setImageResource(icon);
        c.addView(ic, Ui.lpDp(22, 22));
        c.addView(text, Ui.margins(Ui.lp(-2, -2), 8, 0, 0, 0));
        return c;
    }

    private void addChips(LinearLayout h) {
        // Until Car Home is the default home app, Android asks "which home app?" on every Home press.
        if (!Perms.granted(this, Perms.HOME) && !Prefs.on(this, "home_chip_off")) {
            TextView t = Ui.oneLine(Ui.text(this, "Set as home", 16, p.onAccent, true));
            LinearLayout set = Ui.row(this);
            set.setPadding(Ui.dp(12), 0, Ui.dp(14), 0);
            Ui.bg(set, Ui.pressableRound(p, p.accent, 22));
            set.addView(Ui.icon(this, R.drawable.ic_home, p.onAccent), Ui.lpDp(22, 22));
            set.addView(t, Ui.margins(Ui.lp(-2, -2), 8, 0, 0, 0));
            set.setContentDescription(L.t("Make Car Home your home screen"));
            Ui.clickable(set, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Perms.ask(HomeActivity.this, Perms.HOME);
                }
            });
            set.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    Prefs.set(HomeActivity.this, "home_chip_off", true); // testing on a phone: hide it
                    return true;
                }
            });
            h.addView(set, Ui.margins(Ui.lp(-2, Ui.dp(44)), 8, 0, 0, 0));
        }
        weatherIcon = new ImageView(this);
        weatherText = Ui.oneLine(Ui.text(this, "", 18, p.text, true));
        weatherChip = chip(R.drawable.ic_cloud, weatherText, weatherIcon);
        h.addView(weatherChip, Ui.margins(Ui.lp(-2, Ui.dp(44)), 8, 0, 0, 0));
        speedText = Ui.oneLine(Ui.text(this, "", 18, p.text, true));
        speedChip = chip(R.drawable.ic_speed, speedText, null);
        Ui.clickable(speedChip, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!Speed.allowed(HomeActivity.this)) {
                    startActivity(new Intent(HomeActivity.this, SetupActivity.class)
                            .putExtra(SetupActivity.EXTRA_FROM_SETTINGS, true));
                }
            }
        });
        h.addView(speedChip, Ui.margins(Ui.lp(-2, Ui.dp(44)), 8, 0, 0, 0));
        remindText = Ui.oneLine(Ui.text(this, "", 14, p.text, true));
        remindChip = chip(R.drawable.ic_bell, remindText, null);
        remindText.setMaxWidth(Ui.dp(230));
        Ui.clickable(remindChip, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(HomeActivity.this, SettingsActivity.class)
                        .putExtra(SettingsActivity.EXTRA_SECTION, "remind"));
            }
        });
        h.addView(remindChip, Ui.margins(Ui.lp(-2, Ui.dp(44)), 8, 0, 0, 0));
    }

    /** Home and Work buttons, only when turned on and an address is saved. */
    private void addPlaces(LinearLayout h, float height) {
        if (!Prefs.on(this, Prefs.NAV)) return;
        String[][] places = {{Prefs.HOME_ADDR, "Home"}, {Prefs.WORK_ADDR, "Work"}};
        for (String[] pl : places) {
            final String addr = Prefs.get(this, pl[0]).trim();
            if (addr.length() == 0) continue;
            h.addView(Ui.pill(this, p, "Home".equals(pl[1]) ? R.drawable.ic_home : R.drawable.ic_work, pl[1],
                    p.panel, p.text, height, new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            navigateTo(addr);
                        }
                    }), Ui.margins(Ui.lpDp(-2, height), 8, 0, 0, 0));
        }
    }

    private void navigateTo(String addr) {
        Intent nav = new Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=" + Uri.encode(addr)));
        nav.setPackage("com.google.android.apps.maps");
        nav.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(nav);
        } catch (Exception e) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(addr)))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Exception e2) {
                android.widget.Toast.makeText(this, R.string.cannot_open, android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
        }
        DrivingOverlay.afterMapLaunch();
    }

    // ------------------------------------------------------------------ building the screen

    private void build() {
        Ui.init(this);
        L.init(this);
        if (quick != null) {
            quick = null; // the old sheet goes with the old screen
        }
        p = Palette.get(this);
        Ui.applyWindow(this, p);
        builtStamp = Prefs.stamp(this);
        builtApps = AppRepository.version;
        builtNight = Palette.isNight();
        View content = "centre".equals(Prefs.get(this, Prefs.THEME)) ? buildCentre() : buildTiles();
        screen = Ui.frame(this, content, p);
        setContentView(screen);
        updateClock();
        onSpeed();
        onWeather();
        updateRemind();
    }

    /** Theme 1: big tiles, media panel on the driver side. */
    private View buildTiles() {
        LinearLayout root = Ui.col(this);
        root.setPadding(Ui.dp(16), Ui.dp(12), Ui.dp(16), Ui.dp(16));
        root.addView(header(false), Ui.lp(-1, Ui.dp(64)));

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
        root.addView(header(true), Ui.lp(-1, Ui.dp(64)));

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
        addPlaces(bar, 44);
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
        String style = Prefs.get(this, Prefs.CLOCK);
        // Big enough to read at a glance from the driver's seat, all on one line
        time = Ui.text(this, "", 46, p.text, true);
        time.setTypeface(Ui.clockFace(style));
        time.setIncludeFontPadding(false);
        ampm = Ui.text(this, "", 20, p.accent, true);
        date = Ui.oneLine(Ui.text(this, "", 24, p.text, false));
        ImageView settings = Ui.iconButton(this, p, R.drawable.ic_settings, p.panel, p.text, 48, centred, "Settings",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(HomeActivity.this, SettingsActivity.class));
                    }
                });
        ImageView quickButton = Ui.iconButton(this, p, R.drawable.ic_quick, p.panel, p.text, 48, centred, "Quick controls",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        openQuick();
                    }
                });
        if (centred) {
            LinearLayout left = Ui.row(this);
            left.addView(date, new LinearLayout.LayoutParams(0, -2, 1f));
            addChips(left);
            h.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));
            LinearLayout mid = Ui.row(this);
            mid.addView(time);
            mid.addView(ampm, Ui.margins(Ui.lp(-2, -2), 6, 0, 0, 0));
            h.addView(mid, Ui.margins(Ui.lp(-2, -2), 16, 0, 16, 0));
            LinearLayout right = Ui.row(this);
            right.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
            right.addView(quickButton);
            right.addView(settings, Ui.margins(Ui.lpDp(48, 48), 10, 0, 0, 0));
            h.addView(right, new LinearLayout.LayoutParams(0, -2, 1f));
        } else {
            h.addView(time);
            h.addView(ampm, Ui.margins(Ui.lp(-2, -2), 6, 0, 0, 0));
            h.addView(date, Ui.margins(new LinearLayout.LayoutParams(0, -2, 1f), 16, 0, 4, 0));
            addChips(h);
            addPlaces(h, 44);
            h.addView(Ui.iconButton(this, p, R.drawable.ic_apps, p.panel, p.text, 48, false, "All apps",
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            openDrawer();
                        }
                    }), Ui.margins(Ui.lpDp(48, 48), 10, 0, 0, 0));
            h.addView(Ui.iconButton(this, p, R.drawable.ic_edit, p.panel, p.text, 48, false, "Edit shortcuts",
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            editSlot(-1);
                        }
                    }), Ui.margins(Ui.lpDp(48, 48), 10, 0, 0, 0));
            h.addView(quickButton, Ui.margins(Ui.lpDp(48, 48), 10, 0, 0, 0));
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
        // Full day and month on wide screens; short form on 1024-wide head units so nothing is cut
        boolean wide = getResources().getConfiguration().screenWidthDp >= 1150;
        date.setText(new SimpleDateFormat(wide ? "EEEE, d MMMM" : "EEE, d MMM", loc).format(now));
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
        TextView name = Ui.text(this, all ? label : Ui.keep(label), round ? 16 : 22, p.text, true);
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
