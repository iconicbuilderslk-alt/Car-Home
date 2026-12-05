package com.carhome.launcher;

import android.content.Context;

import java.util.Calendar;

/**
 * The colours of every screen. They all come from the chosen wallpaper,
 * so changing the wallpaper re-colours tiles, panels and text together.
 * Picture wallpapers get see-through "glass" panels tinted to match the picture.
 */
public final class Palette {

    // ---- plain colour wallpapers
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

    // ---- picture wallpapers (res/drawable-nodpi/wall_*.jpg), each with the tint its panels take
    public static final String IMAGE_PREFIX = "img:";
    public static final String[] IMAGE_IDS = {"aurora", "sunset", "neon", "city", "galaxy", "trails",
            "ocean", "glacier", "hills", "dunes", "graphite", "carbon",
            "teahills", "coast", "sigiriya", "monsoon", "paddy", "lagoon"};
    public static final String[] IMAGE_NAMES = {"Aurora", "Sunset", "Neon", "City lights", "Galaxy", "Light trails",
            "Ocean", "Glacier", "Misty hills", "Dunes", "Graphite", "Carbon",
            "Tea hills", "Coastline", "Sigiriya dawn", "Monsoon rain", "Paddy fields", "Lagoon dusk"};
    public static final int[] IMAGE_RES = {R.drawable.wall_aurora, R.drawable.wall_sunset, R.drawable.wall_neon,
            R.drawable.wall_city, R.drawable.wall_galaxy, R.drawable.wall_trails, R.drawable.wall_ocean,
            R.drawable.wall_glacier, R.drawable.wall_hills, R.drawable.wall_dunes, R.drawable.wall_graphite,
            R.drawable.wall_carbon, R.drawable.wall_teahills, R.drawable.wall_coast, R.drawable.wall_sigiriya,
            R.drawable.wall_monsoon, R.drawable.wall_paddy, R.drawable.wall_lagoon};
    // how much each picture is darkened so white text stays readable (bright pictures need more)
    private static final int[] IMAGE_SCRIM = {0x33, 0x40, 0x33, 0x33, 0x2A, 0x2A, 0x38, 0x40, 0x8C, 0x80, 0x26, 0x26,
            0x80, 0x38, 0x40, 0x26, 0x80, 0x40};
    private static final int[] IMAGE_TINT = {0xFF06142A, 0xFF2A0F3D, 0xFF1A0630, 0xFF0A0F1E, 0xFF0D0B1E, 0xFF0B1530,
            0xFF062A45, 0xFF0B2540, 0xFF1C3427, 0xFF4A260F, 0xFF101216, 0xFF121316,
            0xFF12301F, 0xFF1A1433, 0xFF2A1A10, 0xFF0D1621, 0xFF183A1C, 0xFF24142F};

    public static final String[] ACCENT_IDS = {"blue", "orange", "green", "yellow", "red", "purple"};
    public static final String[] ACCENT_NAMES = {"Blue", "Orange", "Green", "Yellow", "Red", "Purple"};
    // bright shades for dark wallpapers, deeper shades for light wallpapers
    private static final int[] ACCENT_DARK = {0xFF38BDF8, 0xFFFF9F43, 0xFF34D399, 0xFFFBBF24, 0xFFFB7185, 0xFFC4B5FD};
    private static final int[] ACCENT_LIGHT = {0xFF0369A1, 0xFFC2410C, 0xFF047857, 0xFFA16207, 0xFFBE123C, 0xFF6D28D9};

    public final int bg, panel, panel2, line, text, sub, accent, onAccent, pressed;
    public final boolean light;
    /** Picture behind the screen, or 0 for a plain colour. */
    public final int wallpaperRes;
    /** True when panels are see-through over a picture. */
    public final boolean glass;
    /** Darkening laid over the picture, 0-255. */
    public final int scrim;

    /** Plain colour wallpaper. */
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
        wallpaperRes = 0;
        glass = false;
        scrim = 0;
    }

    /** Picture wallpaper: glass panels in the picture's own tint. */
    private Palette(int image, int acc, boolean opaque) {
        int tint = IMAGE_TINT[image];
        bg = tint;
        text = 0xFFFFFFFF;
        sub = 0xFFD3D9E3;
        light = false;
        accent = ACCENT_DARK[acc];
        onAccent = 0xFF0B1220;
        panel = Ui.alpha(Ui.blend(tint, 0xFFFFFFFF, 0.05f), opaque ? 0xF5 : 0xB8);
        panel2 = Ui.alpha(Ui.blend(tint, 0xFFFFFFFF, 0.16f), opaque ? 0xFF : 0xCC);
        line = Ui.alpha(0xFFFFFFFF, 0x2E);
        pressed = Ui.alpha(Ui.blend(tint, accent, 0.4f), 0xE6);
        wallpaperRes = opaque ? 0 : IMAGE_RES[image];
        glass = !opaque;
        scrim = IMAGE_SCRIM[image];
    }

    public static Palette of(int wall, int acc) {
        return new Palette(clamp(wall, WALLS.length), clamp(acc, ACCENT_DARK.length));
    }

    public static Palette get(Context c) {
        return get(c, false);
    }

    /** @param opaque solid panels (for the driving-mode panel that floats over a map) */
    public static Palette get(Context c, boolean opaque) {
        String w = Prefs.get(c, Prefs.WALL);
        int acc = indexOf(ACCENT_IDS, Prefs.get(c, Prefs.ACCENT), 0);
        if (w.startsWith(IMAGE_PREFIX)) {
            int img = indexOf(IMAGE_IDS, w.substring(IMAGE_PREFIX.length()), 0);
            return new Palette(img, clamp(acc, ACCENT_DARK.length), opaque);
        }
        int wall = indexOf(WALL_IDS, w, 2);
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
