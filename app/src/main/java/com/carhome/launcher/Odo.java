package com.carhome.launcher;

import android.content.Context;
import android.location.Location;

import java.text.NumberFormat;

/**
 * Oil change by kilometres. Apps cannot read the car's own odometer, so Car Home adds up the
 * distance from GPS while it runs. The driver can correct it from the odometer at any time.
 */
public final class Odo {

    public static final String EVERY = "oil_km_every";   // 0 = off, else km between oil changes
    public static final String METRES = "oil_m";         // metres driven since the last change
    public static final String AT_CHANGE = "oil_odo";    // odometer (km) at the last change, optional
    public static final int SOON_KM = 300;               // warn this many km before

    private static Location last;
    private static long pending;                         // metres not yet saved

    private Odo() {
    }

    public static boolean active(Context c) {
        return Prefs.on(c, Prefs.REMIND) && every(c) > 0;
    }

    public static int every(Context c) {
        return Prefs.number(c, EVERY, 0);
    }

    public static int odoAtChange(Context c) {
        return Prefs.number(c, AT_CHANGE, 0);
    }

    public static int kmDriven(Context c) {
        return (int) ((Prefs.getLong(c, METRES) + pending) / 1000);
    }

    public static int kmLeft(Context c) {
        return every(c) - kmDriven(c);
    }

    /** Called with every GPS reading. Skips poor fixes and jumps so parking doesn't add distance. */
    static void track(Context c, Location l) {
        if (!active(c) || l == null) return;
        if (!l.hasAccuracy() || l.getAccuracy() > 25f) {
            return;
        }
        if (last != null) {
            float d = last.distanceTo(l);
            long dt = Math.abs(l.getElapsedRealtimeNanos() - last.getElapsedRealtimeNanos()) / 1000000L;
            boolean moving = (l.hasSpeed() && l.getSpeed() > 1.5f) || d > 15f;
            if (dt > 0 && dt <= 20000 && moving && d / (dt / 1000f) < 70f) {
                pending += Math.round(d);
                if (pending >= 200) flush(c);
            } else if (dt > 20000) {
                // GPS was lost for a while (tunnel, car off): start again from here
                last = l;
                return;
            } else if (!moving) {
                return; // standing still: keep the old point, so GPS drift doesn't add up
            }
        }
        last = l;
    }

    static void flush(Context c) {
        if (pending == 0) return;
        long m = Prefs.getLong(c, METRES) + pending;
        pending = 0;
        Prefs.setLongQuiet(c, METRES, m);
    }

    static void lostSignal() {
        last = null;
    }

    /** "Oil changed today": starts counting from zero. */
    public static void changed(Context c, int odometerNow) {
        pending = 0;
        last = null;
        Prefs.setLong(c, METRES, 0);
        Prefs.set(c, AT_CHANGE, odometerNow > 0 ? String.valueOf(odometerNow) : "");
        Prefs.setQuiet(c, "rem_notified_day", "");
    }

    /** Sets the distance from the odometer reading now (needs the reading at the last change). */
    public static boolean correct(Context c, int odometerNow) {
        int at = odoAtChange(c);
        if (at <= 0 || odometerNow < at) return false;
        pending = 0;
        Prefs.setLong(c, METRES, (odometerNow - at) * 1000L);
        return true;
    }

    public static String km(int km) {
        return NumberFormat.getIntegerInstance().format(km) + " km";
    }

    /** Text for the home screen when the oil change is close, or null. */
    public static String dueText(Context c) {
        if (!active(c)) return null;
        int left = kmLeft(c);
        if (left > SOON_KM) return null;
        String name = L.t("Oil change");
        if (left < 0) return name + " · " + L.t("overdue by") + " " + km(-left);
        return name + " · " + km(left) + " " + L.t("left");
    }
}
