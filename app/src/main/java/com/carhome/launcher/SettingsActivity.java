package com.carhome.launcher;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.widget.DatePicker;
import android.widget.EditText;
import java.text.DateFormat;
import java.util.Calendar;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** All settings: main theme, layout & media, wallpaper & colours, shortcuts, start-up, about. */
public class SettingsActivity extends Activity {

    public static final String EXTRA_SECTION = "section";

    private static final String[][] SECTIONS = {
            {"theme", "Main theme"}, {"layout", "Layout & media"}, {"wall", "Wallpaper & colours"},
            {"shortcuts", "Home shortcuts"}, {"clock", "Clock & standby"}, {"speed", "Speed & weather"},
            {"places", "Home & Work"}, {"remind", "Reminders"}, {"perms", "Permissions"}, {"lang", "Language"},
            {"startup", "Start-up"}, {"about", "About"}
    };

    private String homeAddr;
    private String workAddr;

    private String section = "theme";
    private Palette p;
    private LinearLayout content;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            section = savedInstanceState.getString("section", "theme");
        } else if (getIntent().getStringExtra(EXTRA_SECTION) != null) {
            section = getIntent().getStringExtra(EXTRA_SECTION);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent.getStringExtra(EXTRA_SECTION) != null) section = intent.getStringExtra(EXTRA_SECTION);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        build();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        build();
    }

    @Override
    protected void onResume() {
        super.onResume();
        DrivingOverlay.enterApp(this);
        build(); // permissions may have changed while the user was away
    }

    @Override
    protected void onPause() {
        saveAddresses();
        DrivingOverlay.leaveApp(this);
        super.onPause();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("section", section);
    }

    private void build() {
        saveAddresses();
        Ui.init(this);
        L.init(this);
        p = Palette.get(this);
        Ui.applyWindow(this, p);

        LinearLayout root = Ui.col(this);
        root.setPadding(Ui.dp(16), Ui.dp(12), Ui.dp(16), Ui.dp(16));
        LinearLayout head = Ui.row(this);
        head.addView(Ui.iconButton(this, p, R.drawable.ic_back, p.panel, p.text, 48, false, "Back",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        finish();
                    }
                }));
        head.addView(Ui.text(this, "Settings", 26, p.text, true), Ui.margins(Ui.lp(-2, -2), 14, 0, 0, 0));
        head.addView(Ui.space(this));
        head.addView(Ui.text(this, "Changes apply instantly", 14, p.sub, false));
        root.addView(head, Ui.lp(-1, Ui.dp(52)));

        LinearLayout body = Ui.row(this);
        body.setGravity(Gravity.TOP);
        LinearLayout nav = Ui.col(this);
        nav.setPadding(Ui.dp(10), Ui.dp(10), Ui.dp(10), Ui.dp(10));
        Ui.bg(nav, Ui.round(p.panel, 22, p.line, 1));
        for (final String[] s : SECTIONS) {
            boolean on = s[0].equals(section);
            TextView item = Ui.text(this, s[1], 15, on ? p.text : p.sub, on);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(Ui.dp(14), 0, Ui.dp(10), 0);
            Ui.bg(item, Ui.pressable(Ui.round(on ? Ui.alpha(p.accent, 0x40) : 0, 12),
                    Ui.round(p.pressed, 12), Ui.round(p.panel, 12, p.accent, 2)));
            Ui.clickable(item, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    section = s[0];
                    build();
                }
            });
            nav.addView(item, Ui.margins(Ui.lp(-1, Ui.dp(48)), 0, 0, 0, 4));
        }
        ScrollView navScroll = new ScrollView(this);
        navScroll.setVerticalScrollBarEnabled(false);
        Ui.bg(navScroll, Ui.round(p.panel, 22, p.line, 1));
        nav.setBackground(null);
        navScroll.addView(nav, new FrameLayout.LayoutParams(-1, -2));
        body.addView(navScroll, Ui.lpDp(236, -1));

        ScrollView scroll = new ScrollView(this);
        Ui.bg(scroll, Ui.round(p.panel, 22, p.line, 1));
        content = Ui.col(this);
        content.setPadding(Ui.dp(22), Ui.dp(18), Ui.dp(22), Ui.dp(20));
        scroll.addView(content, new FrameLayout.LayoutParams(-1, -2));
        body.addView(scroll, Ui.margins(new LinearLayout.LayoutParams(0, -1, 1f), 12, 0, 0, 0));
        root.addView(body, Ui.margins(new LinearLayout.LayoutParams(-1, 0, 1f), 0, 12, 0, 0));

        if ("layout".equals(section)) {
            layoutSection();
        } else if ("wall".equals(section)) {
            wallSection();
        } else if ("shortcuts".equals(section)) {
            shortcutsSection();
        } else if ("clock".equals(section)) {
            clockSection();
        } else if ("speed".equals(section)) {
            speedSection();
        } else if ("places".equals(section)) {
            placesSection();
        } else if ("remind".equals(section)) {
            remindSection();
        } else if ("perms".equals(section)) {
            permsSection();
        } else if ("lang".equals(section)) {
            langSection();
        } else if ("startup".equals(section)) {
            startupSection();
        } else if ("about".equals(section)) {
            aboutSection();
        } else {
            themeSection();
        }
        setContentView(Ui.frame(this, root, p));
    }

    // ------------------------------------------------------------------ sections

    private void themeSection() {
        h2("Main theme");
        note("The layout of your home screen. Colours come from your wallpaper. "
                + "Driving mode opens by itself when a map starts.");
        LinearLayout cards = Ui.row(this);
        cards.setGravity(Gravity.TOP);
        String current = Prefs.get(this, Prefs.THEME);
        cards.addView(themeCard("tiles", "Theme 1 · Tiles", "Big tiles, media panel on the driver side", current),
                new LinearLayout.LayoutParams(0, -2, 1f));
        cards.addView(themeCard("centre", "Theme 2 · Centre", "Music in the middle, your apps in the corners", current),
                Ui.margins(new LinearLayout.LayoutParams(0, -2, 1f), 14, 0, 0, 0));
        content.addView(cards, Ui.margins(Ui.lp(-1, -2), 0, 16, 0, 0));
    }

    private View themeCard(final String id, String name, String desc, String current) {
        boolean on = id.equals(current);
        LinearLayout card = Ui.col(this);
        card.setPadding(Ui.dp(12), Ui.dp(12), Ui.dp(12), Ui.dp(12));
        Ui.bg(card, Ui.pressable(Ui.round(p.bg, 18, on ? p.accent : p.line, on ? 2 : 1),
                Ui.round(p.pressed, 18), Ui.round(p.bg, 18, p.accent, 3)));
        card.addView(preview(id), Ui.lp(-1, Ui.dp(150)));
        LinearLayout row = Ui.row(this);
        LinearLayout words = Ui.col(this);
        words.addView(Ui.text(this, name, 16, p.text, true));
        words.addView(Ui.text(this, desc, 13, p.sub, false), Ui.margins(Ui.lp(-2, -2), 0, 4, 0, 0));
        row.addView(words, new LinearLayout.LayoutParams(0, -2, 1f));
        if (on) {
            View check = Ui.iconButton(this, p, R.drawable.ic_check, p.accent, p.onAccent, 28, true, "Selected", null);
            check.setClickable(false);
            check.setFocusable(false);
            row.addView(check);
        }
        card.addView(row, Ui.margins(Ui.lp(-1, -2), 0, 10, 0, 0));
        card.setContentDescription(name);
        Ui.clickable(card, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.set(SettingsActivity.this, Prefs.THEME, id);
                build();
            }
        });
        return card;
    }

    private void layoutSection() {
        h2("Layout & media");
        LinearLayout segs = Ui.row(this);
        segs.setGravity(Gravity.TOP);
        segs.addView(seg("Driver side", Prefs.SIDE, new String[][]{{"left", "Left"}, {"right", "Right"}}),
                new LinearLayout.LayoutParams(0, -2, 1f));
        segs.addView(seg("When music starts", Prefs.MEDIA, new String[][]{{"panel", "Panel"}, {"full", "Full screen"}}),
                Ui.margins(new LinearLayout.LayoutParams(0, -2, 1.2f), 18, 0, 0, 0));
        segs.addView(seg("Text size", Prefs.SIZE, new String[][]{{"normal", "Normal"}, {"large", "Large"}, {"xl", "Extra"}}),
                Ui.margins(new LinearLayout.LayoutParams(0, -2, 1.4f), 18, 0, 0, 0));
        content.addView(segs, Ui.margins(Ui.lp(-1, -2), 0, 14, 0, 14));

        final boolean drive = Prefs.on(this, Prefs.DRIVE);
        boolean overlayOk = DrivingOverlay.canShow(this);
        toggle("Driving mode when a map opens",
                drive && !overlayOk ? "Tap to allow “Display over other apps”, needed for driving mode"
                        : "Map on the passenger side, media panel floats on the driver side",
                drive && overlayOk, new Runnable() {
                    @Override
                    public void run() {
                        if (!DrivingOverlay.canShow(SettingsActivity.this)) {
                            Prefs.set(SettingsActivity.this, Prefs.DRIVE, true);
                            DrivingOverlay.askPermission(SettingsActivity.this);
                        } else {
                            Prefs.set(SettingsActivity.this, Prefs.DRIVE, !drive);
                            build();
                        }
                    }
                });
        if (Build.VERSION.SDK_INT >= 21) {
            final boolean access = MediaControl.hasAccess(this);
            toggle("Show music from every app",
                    access ? "ZLink, G Connect and local players appear in the media panel"
                            : "Tap to allow “Notification access” so the panel can see every player",
                    access, new Runnable() {
                        @Override
                        public void run() {
                            MediaControl.explainAccess(SettingsActivity.this);
                        }
                    });
            String player = Prefs.get(this, Prefs.PLAYER);
            String playerName = player.length() > 0 ? AppRepository.appName(this, player) : null;
            action("Music player", playerName != null ? L.t("Play starts") + " " + playerName
                            : "Not chosen yet: Car Home asks the first time you press Play",
                    "Choose", new Runnable() {
                        @Override
                        public void run() {
                            PlayerActivity.open(SettingsActivity.this, PlayerActivity.MODE_PICK);
                        }
                    });
        } else {
            note("Showing the song from every app needs Android 5.0 or newer. "
                    + "The play, pause and skip buttons still work with your player.");
        }
    }

    private void wallSection() {
        h2("Wallpaper & colours");
        note("Pick a wallpaper. Tiles, panels and text change colour to match it.");
        String wall = Prefs.get(this, Prefs.WALL);

        label("PICTURES");
        LinearLayout pictures = Ui.col(this);
        LinearLayout picRow = null;
        for (int i = 0; i < Palette.IMAGE_IDS.length; i++) {
            if (i % 4 == 0) {
                picRow = Ui.row(this);
                pictures.addView(picRow, Ui.margins(Ui.lp(-1, -2), 0, i == 0 ? 0 : 10, 0, 0));
            }
            final String id = Palette.IMAGE_PREFIX + Palette.IMAGE_IDS[i];
            boolean on = id.equals(wall);
            LinearLayout cell = Ui.col(this);
            cell.setPadding(Ui.dp(5), Ui.dp(5), Ui.dp(5), Ui.dp(7));
            Ui.bg(cell, Ui.pressable(Ui.round(p.bg, 14, on ? p.accent : p.line, on ? 3 : 1),
                    Ui.round(p.pressed, 14), Ui.round(p.bg, 14, p.accent, 3)));
            ImageView pic = new ImageView(this);
            pic.setScaleType(ImageView.ScaleType.CENTER_CROP);
            pic.setImageBitmap(Wallpapers.thumb(this, Palette.IMAGE_RES[i]));
            Ui.bg(pic, Ui.round(p.panel2, 9));
            pic.setClipToOutline(true);
            cell.addView(pic, Ui.lp(-1, Ui.dp(78)));
            TextView name = Ui.oneLine(Ui.text(this, Palette.IMAGE_NAMES[i], 12, p.text, true));
            name.setGravity(Gravity.CENTER);
            cell.addView(name, Ui.margins(Ui.lp(-1, -2), 0, 7, 0, 0));
            cell.setContentDescription(Palette.IMAGE_NAMES[i] + " wallpaper");
            Ui.clickable(cell, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs.set(SettingsActivity.this, Prefs.WALL, id);
                    build();
                }
            });
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, -2, 1f);
            if (i % 4 != 0) plp.leftMargin = Ui.dp(10);
            picRow.addView(cell, plp);
        }
        content.addView(pictures, Ui.lp(-1, -2));

        label("PLAIN COLOURS");
        LinearLayout swatches = Ui.row(this);
        for (int i = 0; i < Palette.WALL_IDS.length; i++) {
            final String id = Palette.WALL_IDS[i];
            boolean on = id.equals(wall);
            boolean lightWall = i >= 5;
            LinearLayout sw = Ui.col(this);
            sw.setPadding(Ui.dp(5), Ui.dp(5), Ui.dp(5), Ui.dp(6));
            Ui.bg(sw, Ui.pressable(Ui.round(p.bg, 14, on ? p.accent : p.line, on ? 2 : 1),
                    Ui.round(p.pressed, 14), Ui.round(p.bg, 14, p.accent, 3)));
            LinearLayout chip = Ui.row(this);
            chip.setGravity(Gravity.BOTTOM);
            chip.setPadding(Ui.dp(6), Ui.dp(6), Ui.dp(6), Ui.dp(6));
            Ui.bg(chip, Ui.round(Palette.wallColor(i), 9, lightWall ? 0xFF9AA1AB : 0xFF3A3D44, 1));
            View a = new View(this);
            Ui.bg(a, Ui.round(Palette.wallPanel(i), 4));
            chip.addView(a, new LinearLayout.LayoutParams(0, Ui.dp(14), 1f));
            View b = new View(this);
            Ui.bg(b, Ui.round(Palette.wallPanel(i), 4));
            chip.addView(b, Ui.margins(new LinearLayout.LayoutParams(0, Ui.dp(22), 1f), 4, 0, 0, 0));
            sw.addView(chip, Ui.lp(-1, Ui.dp(52)));
            TextView name = Ui.text(this, Palette.WALL_NAMES[i], 12, p.text, true);
            name.setGravity(Gravity.CENTER);
            sw.addView(name, Ui.margins(Ui.lp(-1, -2), 0, 6, 0, 0));
            sw.setContentDescription(Palette.WALL_NAMES[i] + " wallpaper");
            Ui.clickable(sw, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs.set(SettingsActivity.this, Prefs.WALL, id);
                    build();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            if (i > 0) lp.leftMargin = Ui.dp(8);
            swatches.addView(sw, lp);
        }
        content.addView(swatches, Ui.margins(Ui.lp(-1, -2), 0, 0, 0, 20));

        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.TOP);
        LinearLayout prev = Ui.col(this);
        prev.addView(Ui.text(this, "PREVIEW", 11, p.sub, true), Ui.margins(Ui.lp(-2, -2), 0, 0, 0, 6));
        prev.addView(preview(Prefs.get(this, Prefs.THEME)), Ui.lp(-1, Ui.dp(150)));
        row.addView(prev, Ui.lpDp(290, -2));

        LinearLayout right = Ui.col(this);
        right.addView(Ui.text(this, "Highlight colour", 15, p.text, true));
        LinearLayout dots = Ui.row(this);
        String acc = Prefs.get(this, Prefs.ACCENT);
        for (int i = 0; i < Palette.ACCENT_IDS.length; i++) {
            final String id = Palette.ACCENT_IDS[i];
            boolean on = id.equals(acc);
            FrameLayout ring = new FrameLayout(this);
            GradientDrawable ringBg = Ui.oval(p.bg);
            ringBg.setStroke(Ui.dp(on ? 3 : 1), on ? p.text : p.line);
            Ui.bg(ring, ringBg);
            int pad = Ui.dp(5);
            ring.setPadding(pad, pad, pad, pad);
            View dot = new View(this);
            Ui.bg(dot, Ui.oval(Palette.accentFor(i, p.light)));
            ring.addView(dot, new FrameLayout.LayoutParams(-1, -1));
            ring.setContentDescription(Palette.ACCENT_NAMES[i]);
            Ui.clickable(ring, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs.set(SettingsActivity.this, Prefs.ACCENT, id);
                    build();
                }
            });
            dots.addView(ring, Ui.margins(Ui.lpDp(46, 46), i == 0 ? 0 : 10, 0, 0, 0));
        }
        right.addView(dots, Ui.margins(Ui.lp(-1, -2), 0, 10, 0, 6));
        content.addView(row, Ui.lp(-1, -2));
        row.addView(right, Ui.margins(new LinearLayout.LayoutParams(0, -2, 1f), 22, 0, 0, 0));
        final boolean dim = Prefs.on(this, Prefs.DIM);
        LinearLayout dimRow = toggleRow("Dim at night", "Pictures and light colours get darker after sunset", dim, new Runnable() {
            @Override
            public void run() {
                Prefs.set(SettingsActivity.this, Prefs.DIM, !dim);
                build();
            }
        });
        right.addView(dimRow, Ui.margins(Ui.lp(-1, Ui.dp(62)), 0, 8, 0, 0));
    }

    private void shortcutsSection() {
        h2("Home shortcuts");
        content.addView(seg("Number of shortcut slots", Prefs.SLOTS, new String[][]{{"4", "4"}, {"6", "6"}, {"8", "8"}}),
                Ui.margins(Ui.lpDp(320, -2), 0, 14, 0, 18));
        LinearLayout choose = Ui.pill(this, p, R.drawable.ic_edit, "Choose apps for each shortcut", p.accent, p.onAccent, 56,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(SettingsActivity.this, EditShortcutsActivity.class));
                    }
                });
        content.addView(choose, Ui.lp(-1, Ui.dp(56)));
        note("Each shortcut opens its own app directly: Radio opens the radio, Music opens your music app, "
                + "G Connect opens Android Auto. You can also hold a shortcut on the home screen to change it.");
    }

    private void clockSection() {
        h2("Clock & standby");
        content.addView(seg("Clock style", Prefs.CLOCK, new String[][]{{"bold", "Bold"}, {"thin", "Thin"},
                {"digital", "Digital"}, {"analog", "Analog"}}), Ui.margins(Ui.lp(-1, -2), 0, 14, 0, 12));
        String style = Prefs.get(this, Prefs.CLOCK);
        LinearLayout sample = Ui.row(this);
        sample.setGravity(Gravity.CENTER);
        Ui.bg(sample, Ui.round(p.glass ? 0x40000000 : p.bg, 16, p.line, 1));
        if ("analog".equals(style)) {
            sample.addView(new AnalogClockView(this, p), Ui.lpDp(110, 110));
        } else {
            boolean h24 = android.text.format.DateFormat.is24HourFormat(this);
            TextView t = Ui.text(this, new java.text.SimpleDateFormat(h24 ? "HH:mm" : "h:mm",
                    java.util.Locale.getDefault()).format(new java.util.Date()), 64, p.text, false);
            t.setTypeface(Ui.clockFace(style));
            sample.addView(t);
        }
        content.addView(sample, Ui.lp(-1, Ui.dp(130)));
        note("Analog shows on the standby clock. The top bar keeps a digital clock in the same weight.");
        final boolean on = Prefs.on(this, Prefs.STANDBY);
        toggle("Standby clock", "A big, calm clock when nobody touches the screen", on, new Runnable() {
            @Override
            public void run() {
                Prefs.set(SettingsActivity.this, Prefs.STANDBY, !on);
                build();
            }
        });
        if (on) {
            content.addView(seg("Start after", Prefs.IDLE, new String[][]{{"1", "1 min"}, {"3", "3 min"},
                    {"5", "5 min"}, {"10", "10 min"}}), Ui.margins(Ui.lpDp(420, -2), 0, 8, 0, 12));
        }
        action("Try it now", "Tap anywhere on the standby clock to come back", "Show clock", new Runnable() {
            @Override
            public void run() {
                startActivity(new Intent(SettingsActivity.this, StandbyActivity.class));
            }
        });
    }

    private void speedSection() {
        h2("Speed & weather");
        boolean loc = Speed.allowed(this);
        if (!loc) {
            action("Location is not allowed", "Needed for speed, the speed alert, video lock and local weather",
                    "Allow", new Runnable() {
                        @Override
                        public void run() {
                            Perms.ask(SettingsActivity.this, Perms.LOCATION);
                        }
                    });
        }
        final boolean speedo = Prefs.on(this, Prefs.SPEEDO);
        toggle("Speedometer", "Your GPS speed in the top bar", speedo, new Runnable() {
            @Override
            public void run() {
                Prefs.set(SettingsActivity.this, Prefs.SPEEDO, !speedo);
                build();
            }
        });
        final boolean alert = Prefs.on(this, Prefs.ALERT);
        toggle("Speed alert", "A short beep when you go over the limit", alert, new Runnable() {
            @Override
            public void run() {
                Prefs.set(SettingsActivity.this, Prefs.ALERT, !alert);
                build();
            }
        });
        if (alert) {
            content.addView(seg("Limit (km/h)", Prefs.LIMIT, new String[][]{{"50", "50"}, {"70", "70"}, {"80", "80"},
                    {"100", "100"}, {"120", "120"}}), Ui.margins(Ui.lpDp(460, -2), 0, 8, 0, 12));
        }
        final boolean weather = Prefs.on(this, Prefs.WEATHER);
        toggle("Weather", "Temperature and chance of rain in the top bar (uses the internet)", weather, new Runnable() {
            @Override
            public void run() {
                Prefs.set(SettingsActivity.this, Prefs.WEATHER, !weather);
                build();
            }
        });
        final boolean lock = Prefs.on(this, Prefs.VLOCK);
        boolean ready = loc && DrivingOverlay.canShow(this);
        toggle("Video lock while driving",
                lock && !ready ? "Needs Location and “Display over other apps”: tap to allow"
                        : "YouTube and other video apps show only sound while the car moves",
                lock && ready, new Runnable() {
                    @Override
                    public void run() {
                        if (!Speed.allowed(SettingsActivity.this)) {
                            Prefs.set(SettingsActivity.this, Prefs.VLOCK, true);
                            Perms.ask(SettingsActivity.this, Perms.LOCATION);
                        } else if (!DrivingOverlay.canShow(SettingsActivity.this)) {
                            Prefs.set(SettingsActivity.this, Prefs.VLOCK, true);
                            DrivingOverlay.askPermission(SettingsActivity.this);
                        } else {
                            Prefs.set(SettingsActivity.this, Prefs.VLOCK, !lock);
                            VideoLock.sync(SettingsActivity.this);
                            build();
                        }
                    }
                });
        note("Weather comes from Open-Meteo. Speed comes from GPS and is a guide only: always follow your "
                + "car's speedometer and the road signs.");
    }

    private void placesSection() {
        h2("Home & Work");
        final boolean on = Prefs.on(this, Prefs.NAV);
        toggle("Home & Work buttons", "One tap starts Google Maps navigation", on, new Runnable() {
            @Override
            public void run() {
                Prefs.set(SettingsActivity.this, Prefs.NAV, !on);
                build();
            }
        });
        homeAddr = Prefs.get(this, Prefs.HOME_ADDR);
        workAddr = Prefs.get(this, Prefs.WORK_ADDR);
        label("HOME ADDRESS");
        content.addView(addressBox(homeAddr, true), Ui.lp(-1, Ui.dp(54)));
        label("WORK ADDRESS");
        content.addView(addressBox(workAddr, false), Ui.lp(-1, Ui.dp(54)));
        note("Type a street address or a place name, for example “Galle Face, Colombo”. "
                + "A button only shows when its address is filled in.");
    }

    private View addressBox(String value, final boolean home) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_POSTAL_ADDRESS);
        e.setText(value);
        e.setHint(L.t(home ? "Home address" : "Work address"));
        e.setTextColor(p.text);
        e.setHintTextColor(p.sub);
        e.setTextSize(17);
        e.setPadding(Ui.dp(16), 0, Ui.dp(16), 0);
        Ui.bg(e, Ui.round(p.panel2, 14, p.line, 1));
        e.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (home) {
                    homeAddr = s.toString();
                } else {
                    workAddr = s.toString();
                }
            }
        });
        return e;
    }

    /** Saves typed addresses when leaving the section, so the home screen redraws once. */
    private void saveAddresses() {
        if (homeAddr != null && !homeAddr.equals(Prefs.get(this, Prefs.HOME_ADDR))) {
            Prefs.set(this, Prefs.HOME_ADDR, homeAddr.trim());
        }
        if (workAddr != null && !workAddr.equals(Prefs.get(this, Prefs.WORK_ADDR))) {
            Prefs.set(this, Prefs.WORK_ADDR, workAddr.trim());
        }
        homeAddr = null;
        workAddr = null;
    }

    private void remindSection() {
        h2("Reminders");
        final boolean on = Prefs.on(this, Prefs.REMIND);
        toggle("Car reminders", "Shown on the home screen a week before, with a notification", on, new Runnable() {
            @Override
            public void run() {
                Prefs.set(SettingsActivity.this, Prefs.REMIND, !on);
                VideoLock.sync(SettingsActivity.this);
                if (!on && !Perms.granted(SettingsActivity.this, Perms.NOTIFY)) {
                    Perms.ask(SettingsActivity.this, Perms.NOTIFY);
                }
                build();
            }
        });
        DateFormat df = DateFormat.getDateInstance(DateFormat.MEDIUM);
        for (int i = 0; i < Reminders.KEYS.length; i++) {
            final String key = Reminders.KEYS[i];
            final long when = Prefs.getLong(this, key);
            String sub;
            if (when == 0) {
                sub = L.t("Not set");
            } else {
                int d = Reminders.daysUntil(when);
                sub = df.format(new java.util.Date(when)) + "  ·  "
                        + (d < 0 ? L.t("overdue") : d == 0 ? L.t("today") : L.t("in") + " " + d + " " + L.t(d == 1 ? "day" : "days"));
            }
            action(Reminders.NAMES[i], sub, when == 0 ? "Set date" : "Change", new Runnable() {
                @Override
                public void run() {
                    pickDate(key, when);
                }
            });
        }
        oilByKm();
    }

    private void oilByKm() {
        label("OIL CHANGE BY KILOMETRES");
        content.addView(seg("Change oil every", Odo.EVERY, new String[][]{{"", "Off"}, {"3000", "3,000 km"},
                {"5000", "5,000 km"}, {"7500", "7,500 km"}, {"10000", "10,000 km"}}), Ui.margins(Ui.lp(-1, -2), 0, 0, 0, 12));
        if (Odo.every(this) <= 0) {
            note("Your car's odometer can't be read by apps, so Car Home counts the kilometres with GPS "
                    + "while it runs. Choose how often your oil is changed to start.");
            return;
        }
        if (!Speed.allowed(this)) {
            action("Location is not allowed", "Needed to count the kilometres you drive", "Allow", new Runnable() {
                @Override
                public void run() {
                    Perms.ask(SettingsActivity.this, Perms.LOCATION);
                }
            });
        }
        int driven = Odo.kmDriven(this);
        int left = Odo.kmLeft(this);
        String sub = Odo.km(driven) + "  ·  " + (left >= 0 ? Odo.km(left) + " " + L.t("left")
                : L.t("overdue by") + " " + Odo.km(-left));
        int at = Odo.odoAtChange(this);
        if (at > 0) sub += "  ·  " + L.t("next at") + " " + Odo.km(at + Odo.every(this)) + " " + L.t("on the odometer");
        action("Driven since the last oil change", sub, "Oil changed today", new Runnable() {
            @Override
            public void run() {
                askOdometer(true);
            }
        });
        if (at > 0) {
            action("Correct from the odometer", "Type the odometer reading now to fix the count", "Correct",
                    new Runnable() {
                        @Override
                        public void run() {
                            askOdometer(false);
                        }
                    });
        }
        note("Your car's odometer can't be read by apps, so Car Home counts the kilometres with GPS while it runs. "
                + "You are reminded " + Odo.SOON_KM + " km before. Correct it from the odometer now and then.");
    }

    /** Asks for the odometer reading: after an oil change (optional) or to correct the count. */
    private void askOdometer(final boolean changed) {
        final EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        e.setHint(L.t("Odometer, km"));
        e.setTextSize(20);
        android.widget.FrameLayout box = new android.widget.FrameLayout(this);
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), 0);
        box.addView(e);
        android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(this)
                .setTitle(L.t(changed ? "Oil changed today" : "Correct from the odometer"))
                .setMessage(L.t(changed ? "Type the odometer reading if you can see it (optional). It lets you correct the count later."
                        : "Type the odometer reading now."))
                .setView(box)
                .setPositiveButton(L.t(changed ? "Start counting" : "Correct"),
                        new android.content.DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(android.content.DialogInterface d, int which) {
                                int km = 0;
                                try {
                                    km = Integer.parseInt(e.getText().toString().trim());
                                } catch (NumberFormatException ignored) {
                                }
                                if (changed) {
                                    Odo.changed(SettingsActivity.this, km);
                                } else if (!Odo.correct(SettingsActivity.this, km)) {
                                    android.widget.Toast.makeText(SettingsActivity.this,
                                            L.t("That is less than the reading at the last oil change"),
                                            android.widget.Toast.LENGTH_LONG).show();
                                }
                                VideoLock.sync(SettingsActivity.this);
                                build();
                            }
                        })
                .setNegativeButton(L.t("Cancel"), null);
        b.show();
    }

    private void pickDate(final String key, long current) {
        Calendar c = Calendar.getInstance();
        if (current != 0) c.setTimeInMillis(current);
        DatePickerDialog d = new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view, int y, int m, int day) {
                Calendar picked = Calendar.getInstance();
                picked.set(y, m, day, 12, 0, 0);
                Prefs.setLong(SettingsActivity.this, key, picked.getTimeInMillis());
                Prefs.setQuiet(SettingsActivity.this, "rem_notified_day", "");
                build();
            }
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        if (current != 0) {
            d.setButton(DatePickerDialog.BUTTON_NEUTRAL, L.t("Clear"), new android.content.DialogInterface.OnClickListener() {
                @Override
                public void onClick(android.content.DialogInterface dialog, int which) {
                    Prefs.setLong(SettingsActivity.this, key, 0);
                    build();
                }
            });
        }
        d.show();
    }

    private void permsSection() {
        h2("Permissions");
        note("What Car Home may use, and why. Storage, phone, contacts and camera are not needed.");
        for (final String id : Perms.ALL) {
            boolean ok = Perms.granted(this, id);
            action(Perms.title(id), Perms.reason(id), ok ? "Allowed" : "Allow", new Runnable() {
                @Override
                public void run() {
                    Perms.ask(SettingsActivity.this, id);
                }
            });
        }
    }

    private void langSection() {
        h2("Language");
        note("Car Home's own words. App names and song titles stay as they are.");
        String current = Prefs.get(this, Prefs.LANG);
        for (int i = 0; i < L.IDS.length; i++) {
            final String id = L.IDS[i];
            boolean on = id.equals(current);
            LinearLayout row = Ui.row(this);
            row.setPadding(Ui.dp(14), 0, Ui.dp(14), 0);
            Ui.bg(row, Ui.pressable(Ui.round(on ? Ui.alpha(p.accent, 0x40) : 0, 14, on ? p.accent : p.line, on ? 2 : 1),
                    Ui.round(p.pressed, 14), Ui.round(p.panel, 14, p.accent, 3)));
            TextView name = new TextView(this); // not translated: each language in its own words
            name.setText(L.NAMES[i]);
            name.setTextSize(17 * Prefs.textScale(this));
            name.setTextColor(p.text);
            name.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            row.addView(name, new LinearLayout.LayoutParams(0, -2, 1f));
            if (on) {
                View check = Ui.iconButton(this, p, R.drawable.ic_check, p.accent, p.onAccent, 28, true, "Selected", null);
                check.setClickable(false);
                row.addView(check);
            }
            Ui.clickable(row, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs.set(SettingsActivity.this, Prefs.LANG, id);
                    L.init(SettingsActivity.this);
                    build();
                }
            });
            content.addView(row, Ui.margins(Ui.lp(-1, Ui.dp(56)), 0, i == 0 ? 14 : 8, 0, 0));
        }
    }

    private void startupSection() {
        h2("Start-up");
        final boolean land = Prefs.on(this, Prefs.LAND);
        toggle("Always landscape", "Never turns the screen sideways", land, new Runnable() {
            @Override
            public void run() {
                Prefs.set(SettingsActivity.this, Prefs.LAND, !land);
                build();
            }
        });
        final boolean hideNav = Prefs.on(this, Prefs.HIDE_NAV);
        toggle("Hide the Android navigation bar", "Use your car's Back and Home keys, or Car Home's buttons. "
                + "Swipe from the edge to see the bar for a moment", hideNav, new Runnable() {
            @Override
            public void run() {
                Prefs.set(SettingsActivity.this, Prefs.HIDE_NAV, !hideNav);
                build();
            }
        });
        boolean buttons = NavButtons.enabled(this);
        action("Back and Home buttons over apps",
                buttons ? "On · hold a button and drag to move it up or down"
                        : "Big buttons on the driver side of every app. Turned on in Android's Accessibility settings",
                buttons ? "Settings" : "Turn on", new Runnable() {
                    @Override
                    public void run() {
                        Perms.ask(SettingsActivity.this, Perms.BUTTONS);
                    }
                });
        if (!buttons || !MediaControl.hasAccess(this)) {
            content.addView(PlayerActivity.restrictedHelp(this, p), Ui.margins(Ui.lp(-1, -2), 0, 4, 0, 12));
        }
        boolean isHome = Perms.granted(this, Perms.HOME);
        action("Make Car Home your home screen",
                "Then it opens by itself every time the car starts, and the Home button comes here",
                isHome ? "Allowed" : "Set as home", new Runnable() {
                    @Override
                    public void run() {
                        Perms.ask(SettingsActivity.this, Perms.HOME);
                    }
                });
    }

    private void aboutSection() {
        h2("About");
        String version = "1.0";
        try {
            version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) {
        }
        content.addView(Ui.text(this, "Car Home · version " + version, 16, p.text, true), Ui.margins(Ui.lp(-2, -2), 0, 14, 0, 4));
        note("A home screen for Android car head units.");
        // Real Android version, since some head units hide it (e.g. "APN_OS")
        note("Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ") · " + Build.MANUFACTURER + " " + Build.MODEL);
        note("Media access: " + (MediaControl.hasAccess(this) ? "allowed" : "not allowed")
                + "   ·   Driving mode over maps: " + (DrivingOverlay.canShow(this) ? "allowed" : "not allowed"));
        note("Car Home reads the song name from the app that is playing, only to show it on screen. "
                + "Nothing is stored or sent anywhere.");
    }

    // ------------------------------------------------------------------ pieces

    private void h2(String s) {
        content.addView(Ui.text(this, s, 20, p.text, true));
    }

    private void note(String s) {
        TextView t = Ui.text(this, s, 14, p.sub, false);
        t.setLineSpacing(Ui.dp(3), 1f);
        content.addView(t, Ui.margins(Ui.lp(-1, -2), 0, 8, 0, 0));
    }

    private View seg(String label, final String key, String[][] options) {
        LinearLayout col = Ui.col(this);
        col.addView(Ui.text(this, label, 14, p.text, true));
        LinearLayout row = Ui.row(this);
        String current = Prefs.get(this, key);
        for (int i = 0; i < options.length; i++) {
            final String id = options[i][0];
            boolean on = id.equals(current);
            TextView b = Ui.oneLine(Ui.text(this, options[i][1], 14, on ? p.onAccent : p.text, true));
            b.setGravity(Gravity.CENTER);
            Ui.bg(b, Ui.pressable(on ? Ui.round(p.accent, 12) : Ui.round(0, 12, p.line, 1),
                    Ui.round(p.pressed, 12), Ui.round(on ? p.accent : 0, 12, p.text, 2)));
            Ui.clickable(b, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs.set(SettingsActivity.this, key, id);
                    VideoLock.sync(SettingsActivity.this); // oil km counting may start or stop
                    build();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(46), 1f);
            if (i > 0) lp.leftMargin = Ui.dp(6);
            row.addView(b, lp);
        }
        col.addView(row, Ui.margins(Ui.lp(-1, -2), 0, 8, 0, 0));
        return col;
    }

    private void toggle(String title, String sub, boolean on, Runnable flip) {
        content.addView(toggleRow(title, sub, on, flip), Ui.lp(-1, Ui.dp(66)));
    }

    private LinearLayout toggleRow(String title, String sub, boolean on, final Runnable flip) {
        LinearLayout row = Ui.row(this);
        Ui.bg(row, Ui.pressable(topLine(0), topLine(p.pressed), topLine(Ui.alpha(p.accent, 0x30))));
        LinearLayout words = Ui.col(this);
        words.addView(Ui.text(this, title, 15, p.text, true));
        words.addView(Ui.text(this, sub, 13, p.sub, false), Ui.margins(Ui.lp(-2, -2), 0, 4, 0, 0));
        row.addView(words, Ui.margins(new LinearLayout.LayoutParams(0, -2, 1f), 0, 0, 12, 0));
        FrameLayout track = new FrameLayout(this);
        Ui.bg(track, Ui.round(on ? p.accent : p.line, 15));
        int pad = Ui.dp(3);
        track.setPadding(pad, pad, pad, pad);
        View knob = new View(this);
        Ui.bg(knob, Ui.oval(0xFFFFFFFF));
        track.addView(knob, new FrameLayout.LayoutParams(Ui.dp(24), Ui.dp(24),
                (on ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL));
        row.addView(track, Ui.lpDp(54, 30));
        row.setContentDescription(title + (on ? ", on" : ", off"));
        Ui.clickable(row, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                flip.run();
            }
        });
        return row;
    }

    private void action(String title, String sub, String button, final Runnable go) {
        LinearLayout row = Ui.row(this);
        Ui.bg(row, topLine(0));
        LinearLayout words = Ui.col(this);
        words.addView(Ui.text(this, title, 15, p.text, true));
        words.addView(Ui.text(this, sub, 13, p.sub, false), Ui.margins(Ui.lp(-2, -2), 0, 4, 0, 0));
        row.addView(words, Ui.margins(new LinearLayout.LayoutParams(0, -2, 1f), 0, 0, 12, 0));
        row.addView(Ui.pill(this, p, 0, button, p.panel2, p.text, 46, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                go.run();
            }
        }));
        content.addView(row, Ui.lp(-1, Ui.dp(70)));
    }

    /** A row background with a thin line on top. */
    private android.graphics.drawable.Drawable topLine(int fill) {
        GradientDrawable line = new GradientDrawable();
        line.setColor(p.line);
        GradientDrawable body = new GradientDrawable();
        body.setColor(fill == 0 ? p.panel : fill);
        android.graphics.drawable.LayerDrawable d =
                new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{line, body});
        d.setLayerInset(1, 0, Ui.dp(1), 0, 0);
        return d;
    }

    /** Small picture of a theme, drawn in the current wallpaper colours. */
    private View preview(String theme) {
        LinearLayout box = Ui.row(this);
        box.setGravity(Gravity.FILL_VERTICAL);
        box.setPadding(Ui.dp(10), Ui.dp(10), Ui.dp(10), Ui.dp(10));
        Ui.bg(box, Ui.round(p.glass ? 0x33000000 : p.bg, 12, p.line, 1));
        if ("centre".equals(theme)) {
            box.addView(miniGrid(2, 2), Ui.lpDp(60, -1));
            FrameLayout mid = new FrameLayout(this);
            Ui.bg(mid, Ui.round(p.panel, 12));
            View ring = new View(this);
            GradientDrawable r = Ui.oval(p.bg);
            r.setStroke(Ui.dp(4), p.accent);
            Ui.bg(ring, r);
            mid.addView(ring, new FrameLayout.LayoutParams(Ui.dp(56), Ui.dp(56), Gravity.CENTER));
            box.addView(mid, Ui.margins(new LinearLayout.LayoutParams(0, -1, 1f), 6, 0, 6, 0));
            box.addView(miniGrid(2, 2), Ui.lpDp(60, -1));
        } else {
            box.addView(miniGrid(4, 2), new LinearLayout.LayoutParams(0, -1, 1f));
            LinearLayout side = Ui.col(this);
            side.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
            side.setPadding(0, 0, 0, Ui.dp(10));
            Ui.bg(side, Ui.round(p.panel, 8));
            View dot = new View(this);
            Ui.bg(dot, Ui.oval(p.accent));
            side.addView(dot, Ui.lpDp(20, 20));
            box.addView(side, Ui.margins(Ui.lpDp(64, -1), 6, 0, 0, 0));
        }
        if (!p.glass) return box;
        FrameLayout withPicture = new FrameLayout(this);
        ImageView pic = new ImageView(this);
        pic.setScaleType(ImageView.ScaleType.CENTER_CROP);
        pic.setImageBitmap(Wallpapers.thumb(this, p.wallpaperRes));
        Ui.bg(pic, Ui.round(p.bg, 12));
        pic.setClipToOutline(true);
        withPicture.addView(pic, new FrameLayout.LayoutParams(-1, -1));
        withPicture.addView(box, new FrameLayout.LayoutParams(-1, -1));
        return withPicture;
    }

    private void label(String s) {
        content.addView(Ui.text(this, s, 12, p.accent, true), Ui.margins(Ui.lp(-2, -2), 0, 18, 0, 10));
    }

    private View miniGrid(int cols, int rows) {
        LinearLayout g = Ui.col(this);
        for (int r = 0; r < rows; r++) {
            LinearLayout row = Ui.row(this);
            row.setGravity(Gravity.FILL_VERTICAL);
            for (int k = 0; k < cols; k++) {
                View cell = new View(this);
                Ui.bg(cell, Ui.round(p.panel, 6));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
                if (k > 0) lp.leftMargin = Ui.dp(5);
                row.addView(cell, lp);
            }
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, 0, 1f);
            if (r > 0) rlp.topMargin = Ui.dp(5);
            g.addView(row, rlp);
        }
        return g;
    }

    private void openSystem(String action) {
        try {
            startActivity(new Intent(action));
        } catch (Exception e) {
            Toast.makeText(this, R.string.cannot_open, Toast.LENGTH_SHORT).show();
        }
    }
}
