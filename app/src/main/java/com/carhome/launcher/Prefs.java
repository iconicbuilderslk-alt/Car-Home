package com.carhome.launcher;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Every setting the user can change, stored on the device. */
public final class Prefs {

    public static final String ALL_APPS = "@all_apps";
    public static final int MAX_SLOTS = 8;

    // Keys and default values
    public static final String THEME = "theme";       // tiles | centre
    public static final String WALL = "wall";         // see Palette.WALL_IDS
    public static final String ACCENT = "accent";     // see Palette.ACCENT_IDS
    public static final String SIDE = "side";         // left | right (driver side)
    public static final String MEDIA = "media";       // panel | full
    public static final String SIZE = "size";         // normal | large | xl
    public static final String SLOTS = "slots";       // 4 | 6 | 8
    public static final String DRIVE = "drive";       // driving mode overlay on maps
    public static final String DIM = "dim";           // darker colours at night
    public static final String LAND = "land";         // always landscape
    public static final String SPEEDO = "speedo";     // speedometer on the home screen
    public static final String ALERT = "alert";       // beep above the speed limit
    public static final String LIMIT = "limit";       // speed limit in km/h
    public static final String WEATHER = "weather";   // weather in the top bar
    public static final String NAV = "nav";           // Home / Work buttons (off until set up)
    public static final String HOME_ADDR = "home_addr";
    public static final String WORK_ADDR = "work_addr";
    public static final String REMIND = "remind";     // licence / insurance / oil reminders (off until set up)
    public static final String STANDBY = "standby";   // standby clock when idle
    public static final String IDLE = "idle";         // minutes before standby
    public static final String CLOCK = "clock";       // bold | thin | digital | analog
    public static final String VLOCK = "vlock";       // video lock while driving (off until turned on)
    public static final String LANG = "lang";         // auto | en | si | hi | ms | id
    public static final String SETUP_DONE = "setup_done";
    public static final String HIDE_NAV = "hide_nav";
    public static final String PLAYER = "player";        // package of the chosen music player, "" = ask   // hide Android's navigation bar on Car Home screens

    private static final String FILE = "carhome";
    private static final String STAMP = "stamp";
    private static final String READY = "defaults_done";

    private Prefs() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static String get(Context c, String key) {
        return sp(c).getString(key, defaultOf(key));
    }

    public static boolean on(Context c, String key) {
        // Every switch starts on, except the ones the user sets up first
        boolean off = LAND.equals(key) || NAV.equals(key) || REMIND.equals(key) || VLOCK.equals(key)
                || SETUP_DONE.equals(key);
        return sp(c).getBoolean(key, !off);
    }

    public static void set(Context c, String key, String value) {
        sp(c).edit().putString(key, value).putInt(STAMP, stamp(c) + 1).apply();
    }

    public static void set(Context c, String key, boolean value) {
        sp(c).edit().putBoolean(key, value).putInt(STAMP, stamp(c) + 1).apply();
    }

    /** Changes every time a setting changes, so screens know when to redraw. */
    public static int stamp(Context c) {
        return sp(c).getInt(STAMP, 0);
    }

    private static String defaultOf(String key) {
        if (THEME.equals(key)) return "tiles";
        if (WALL.equals(key)) return "img:aurora";
        if (ACCENT.equals(key)) return "blue";
        if (SIDE.equals(key)) return "right";   // right-hand-drive cars (Sri Lanka, UK, India, Japan...)
        if (MEDIA.equals(key)) return "panel";
        if (SIZE.equals(key)) return "large";
        if (SLOTS.equals(key)) return "8";
        if (LIMIT.equals(key)) return "100";
        if (IDLE.equals(key)) return "3";
        if (CLOCK.equals(key)) return "bold";
        if (LANG.equals(key)) return "auto";
        return "";
    }

    public static long getLong(Context c, String key) {
        return sp(c).getLong(key, 0L);
    }

    public static void setLong(Context c, String key, long value) {
        sp(c).edit().putLong(key, value).putInt(STAMP, stamp(c) + 1).apply();
    }

    /** Saves a number without making screens redraw (the oil-change distance, saved often). */
    public static void setLongQuiet(Context c, String key, long value) {
        sp(c).edit().putLong(key, value).apply();
    }

    /** Saves text without making screens redraw (used while typing an address). */
    public static void setQuiet(Context c, String key, String value) {
        sp(c).edit().putString(key, value).apply();
    }

    public static int number(Context c, String key, int fallback) {
        try {
            return Integer.parseInt(get(c, key));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static int slotCount(Context c) {
        try {
            int n = Integer.parseInt(get(c, SLOTS));
            return n == 4 || n == 6 ? n : 8;
        } catch (NumberFormatException e) {
            return 8;
        }
    }

    public static float textScale(Context c) {
        String s = get(c, SIZE);
        if ("normal".equals(s)) return 0.9f;
        if ("xl".equals(s)) return 1.15f;
        return 1f;
    }

    // ------------------------------------------------------------------ shortcut slots

    public static String slot(Context c, int i) {
        String v = sp(c).getString("slot_" + i, "");
        return v == null ? "" : v;
    }

    public static void setSlot(Context c, int i, String key) {
        sp(c).edit().putString("slot_" + i, key == null ? "" : key).putInt(STAMP, stamp(c) + 1).apply();
    }

    public static boolean defaultsDone(Context c) {
        return sp(c).getBoolean(READY, false);
    }

    /** First start: Maps, G Connect, Music, Tamil Radio, YouTube, two free spaces, All apps. */
    public static void assignDefaults(Context c, List<AppInfo> apps) {
        Set<String> used = new HashSet<String>();
        String[] slots = new String[MAX_SLOTS];
        slots[0] = find(apps, used, AppRepository.NAV_PACKAGES, "maps", "navi", "waze", "sygic", "igo");
        slots[1] = find(apps, used, null, "g connect", "gconnect", "zlink", "carplay", "android auto", "autolink");
        slots[2] = find(apps, used, AppRepository.MUSIC_PACKAGES, "music", "spotify", "audio");
        slots[3] = find(apps, used, null, "tamil radio", "tamil fm", "tamil", "radio", "fm ", " fm");
        slots[4] = find(apps, used, new String[]{"com.google.android.youtube"}, "youtube");
        slots[5] = "";   // free space for the user's own app
        slots[6] = "";   // free space for the user's own app
        slots[7] = ALL_APPS;
        SharedPreferences.Editor e = sp(c).edit();
        for (int i = 0; i < MAX_SLOTS; i++) {
            e.putString("slot_" + i, slots[i] == null ? "" : slots[i]);
        }
        e.putBoolean(READY, true).putInt(STAMP, stamp(c) + 1).apply();
    }

    public static void resetSlots(Context c, List<AppInfo> apps) {
        assignDefaults(c, apps);
    }

    private static String find(List<AppInfo> apps, Set<String> used, String[] packages, String... words) {
        if (packages != null) {
            for (String pkg : packages) {
                for (AppInfo a : apps) {
                    if (a.component.getPackageName().equals(pkg) && !used.contains(a.key())) {
                        used.add(a.key());
                        return a.key();
                    }
                }
            }
        }
        for (String w : words) {
            for (AppInfo a : apps) {
                String label = " " + a.label.toLowerCase(Locale.US) + " ";
                if (label.contains(w) && !used.contains(a.key())) {
                    used.add(a.key());
                    return a.key();
                }
            }
        }
        return "";
    }
}
