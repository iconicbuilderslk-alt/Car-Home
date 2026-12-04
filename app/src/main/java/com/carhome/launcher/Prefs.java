package com.carhome.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.List;

/** Saves the dock favourites and the app chosen for each home tile. */
public final class Prefs {

    private static final String FILE = "carhome";
    private static final String KEY_DOCK = "dock";
    private static final String SEP = "|";

    private Prefs() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static List<String> getDock(Context c) {
        List<String> out = new ArrayList<String>();
        String raw = sp(c).getString(KEY_DOCK, "");
        if (raw == null || raw.length() == 0) {
            return out;
        }
        for (String s : raw.split("\\|")) {
            if (s.length() > 0 && !out.contains(s)) {
                out.add(s);
            }
        }
        return out;
    }

    public static void setDock(Context c, List<String> keys) {
        sp(c).edit().putString(KEY_DOCK, TextUtils.join(SEP, keys)).apply();
    }

    /** @return false if the app was already in the dock */
    public static boolean addToDock(Context c, String key) {
        List<String> list = getDock(c);
        if (list.contains(key)) {
            return false;
        }
        list.add(key);
        setDock(c, list);
        return true;
    }

    public static void removeFromDock(Context c, String key) {
        List<String> list = getDock(c);
        if (list.remove(key)) {
            setDock(c, list);
        }
    }

    public static String getTile(Context c, String tileId) {
        return sp(c).getString("tile_" + tileId, null);
    }

    public static void setTile(Context c, String tileId, String key) {
        SharedPreferences.Editor e = sp(c).edit();
        if (key == null) {
            e.remove("tile_" + tileId);
        } else {
            e.putString("tile_" + tileId, key);
        }
        e.apply();
    }
}
