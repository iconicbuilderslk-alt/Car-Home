package com.carhome.launcher;

import android.content.Context;

import java.util.Calendar;

/**
 * The colours of every screen. They all come from the chosen wallpaper colour,
 * so changing the wallpaper re-colours tiles, panels and text together.
 */
public final class Palette {

    public static final String[] WALL_IDS = {"black", "charcoal", "navy", "green", "maroon", "grey", "white"};
    public static final String[] WALL_NAMES = {"Black", "Charcoal", "Navy", "Green", "Maroon", "Grey", "White"};
    // background, panel, line, text, secondary text
    private static final int[][] WALLS = {
            {0xFF000000, 0xFF161616, 0xFF2A2A2A, 0xFFFFFFFF, 0xFFA3A3A3},
            {0xFF1E1F22, 0xFF2B2D31, 0xFF3B3E44, 0xFFFFFFFF, 0xFFB0B4BB},
            {0xFF0B1220, 0xFF16213A, 0xFF26324D, 0xFFFFFFFF, 0xFFA9B6CF},
            {0xFF08130F, 0xFF132A20, 0xFF1E3A2E, 0xFFFFFFFF, 0xFFA7C4B5},
            {0xFF1A0A0E, 0xFF2C131B, 0xFF42202A, 0xFFFFFFFF, 0xFFCDB4BA},
            {0xFFC3C8CF, 0xFFE2E5E9, 0xFFA9AFB8, 0xFF111827, 0xFF374151},
            {0xFFF4F5F7, 0xFFFFFFFF, 0xFFD5D9E0, 0xFF0B1220, 0xFF475569},
    };

    public static final String[] ACCENT_IDS = {"blue", "orange", "green", "yellow", "red", "purple"};
    public static final String[] ACCENT_NAMES = {"Blue", "Orange", "Green", "Yellow", "Red", "Purple"};
    // bright shades for dark wallpapers, deeper shades for light wallpapers
    private static final int[] ACCENT_DARK = {0xFF38BDF8, 0xFFFF9F43, 0xFF34D399, 0xFFFBBF24, 0xFFFB7185, 0xFFC4B5FD};
    private static final int[] ACCENT_LIGHT = {0xFF0369A1, 0xFFC2410C, 0xFF047857, 0xFFA16207, 0xFFBE123C, 0xFF6D28D9};

    public final int bg, panel, panel2, line, text, sub, accent, onAccent, pressed;
    public final boolean light;

    private Palette(int wall, int acc) {
        int[] w = WALLS[wall];
        bg = w[0];
        panel = w[1];
        line = w[2];
        text = w[3];
        sub = w[4];
        light = wall >= 5;
        accent = light ? ACCENT_LIGHT[acc] : ACCENT_DARK[acc];
        onAccent = light ? 0xFFFFFFFF : bg;
        panel2 = Ui.blend(panel, text, 0.07f);
        pressed = Ui.blend(panel, accent, 0.3f);
    }

    public static Palette of(int wall, int acc) {
        return new Palette(clamp(wall, WALLS.length), clamp(acc, ACCENT_DARK.length));
    }

    public static Palette get(Context c) {
        int wall = indexOf(WALL_IDS, Prefs.get(c, Prefs.WALL), 2);
        int acc = indexOf(ACCENT_IDS, Prefs.get(c, Prefs.ACCENT), 0);
        if (wall >= 5 && isNight() && Prefs.on(c, Prefs.DIM)) {
            wall = 1; // light wallpapers turn charcoal after dark
        }
        return of(wall, acc);
    }

    public static boolean isNight() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return h >= 19 || h < 6;
    }

    public static int wallColor(int i) {
        return WALLS[i][0];
    }

    public static int wallPanel(int i) {
        return WALLS[i][1];
    }

    public static int accentFor(int i, boolean lightWall) {
        return lightWall ? ACCENT_LIGHT[i] : ACCENT_DARK[i];
    }

    public static int indexOf(String[] ids, String id, int fallback) {
        for (int i = 0; i < ids.length; i++) {
            if (ids[i].equals(id)) return i;
        }
        return fallback;
    }

    private static int clamp(int i, int n) {
        return i < 0 ? 0 : (i >= n ? n - 1 : i);
    }
}
