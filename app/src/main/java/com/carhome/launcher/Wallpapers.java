package com.carhome.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.DisplayMetrics;

import java.util.HashMap;
import java.util.Map;

/** Loads the picture wallpapers at the right size for the screen, and keeps them ready. */
public final class Wallpapers {

    private static int fullRes;
    private static Bitmap full;
    private static final Map<Integer, Bitmap> THUMBS = new HashMap<Integer, Bitmap>();

    private Wallpapers() {
    }

    /** The wallpaper scaled down only as far as the screen allows, so it stays sharp. */
    public static Bitmap full(Context c, int res) {
        if (res == fullRes && full != null) return full;
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        int need = Math.max(dm.widthPixels, dm.heightPixels);
        full = decode(c, res, need);
        fullRes = res;
        return full;
    }

    /** Small copy for the wallpaper picker. */
    public static Bitmap thumb(Context c, int res) {
        Bitmap b = THUMBS.get(res);
        if (b == null) {
            b = decode(c, res, 320);
            THUMBS.put(res, b);
        }
        return b;
    }

    private static Bitmap decode(Context c, int res, int targetLongSide) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeResource(c.getResources(), res, o);
        int longSide = Math.max(o.outWidth, o.outHeight);
        int sample = 1;
        while (longSide / (sample * 2) >= targetLongSide) {
            sample *= 2;
        }
        BitmapFactory.Options d = new BitmapFactory.Options();
        d.inSampleSize = sample;
        try {
            return BitmapFactory.decodeResource(c.getResources(), res, d);
        } catch (OutOfMemoryError e) {
            d.inSampleSize = sample * 2;
            return BitmapFactory.decodeResource(c.getResources(), res, d);
        }
    }
}
