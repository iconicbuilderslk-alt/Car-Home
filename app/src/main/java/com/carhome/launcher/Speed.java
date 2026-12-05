package com.carhome.launcher;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.Looper;
import android.os.SystemClock;

import java.util.ArrayList;
import java.util.List;

/** GPS speed for the speedometer, the speed alert and the video lock. Only runs while something needs it. */
public final class Speed {

    public interface Listener {
        void onSpeed();
    }

    /** Current speed in km/h, or -1 when unknown. */
    public static float kmh = -1f;
    private static long at;
    private static long lastBeep;
    private static int users;
    private static LocationManager manager;
    private static LocationListener listener;
    private static Context app;
    private static final List<Listener> LISTENERS = new ArrayList<Listener>();

    private Speed() {
    }

    public static boolean allowed(Context c) {
        return c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    public static void add(Listener l) {
        if (!LISTENERS.contains(l)) LISTENERS.add(l);
    }

    public static void remove(Listener l) {
        LISTENERS.remove(l);
    }

    /** True when the car is moving faster than walking pace (speed read in the last 10 s). */
    public static boolean moving() {
        return kmh > 10f && SystemClock.elapsedRealtime() - at < 10000;
    }

    public static boolean overLimit(Context c) {
        return kmh > Prefs.number(c, Prefs.LIMIT, 100);
    }

    /** Starts GPS updates (counted: every start needs one stop). */
    public static void start(Context c) {
        users++;
        if (listener != null || !allowed(c)) return;
        app = c.getApplicationContext();
        manager = (LocationManager) app.getSystemService(Context.LOCATION_SERVICE);
        if (manager == null) return;
        listener = new LocationListener() {
            @Override
            public void onLocationChanged(Location l) {
                update(l);
            }

            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {
            }

            @Override
            public void onProviderEnabled(String provider) {
            }

            @Override
            public void onProviderDisabled(String provider) {
                kmh = -1f;
                Odo.lostSignal();
                tell();
            }
        };
        try {
            manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, listener, Looper.getMainLooper());
            Location last = manager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (last == null) last = manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            Weather.location(last);
        } catch (SecurityException | IllegalArgumentException e) {
            listener = null;
        }
    }

    public static void stop() {
        if (users > 0) users--;
        if (users == 0 && listener != null && manager != null) {
            if (app != null) Odo.flush(app);
            Odo.lostSignal();
            manager.removeUpdates(listener);
            listener = null;
            kmh = -1f;
        }
    }

    private static void update(Location l) {
        kmh = l.hasSpeed() ? l.getSpeed() * 3.6f : 0f;
        at = SystemClock.elapsedRealtime();
        Weather.location(l);
        if (app != null) Odo.track(app, l);
        if (app != null && Prefs.on(app, Prefs.ALERT) && overLimit(app)
                && SystemClock.elapsedRealtime() - lastBeep > 15000) {
            lastBeep = SystemClock.elapsedRealtime();
            beep();
        }
        if (app != null) VideoLock.check(app);
        tell();
    }

    private static void beep() {
        try {
            final ToneGenerator t = new ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90);
            t.startTone(ToneGenerator.TONE_PROP_BEEP2, 400);
            new android.os.Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    t.release();
                }
            }, 800);
        } catch (RuntimeException ignored) {
        }
    }

    private static void tell() {
        for (Listener l : new ArrayList<Listener>(LISTENERS)) l.onSpeed();
    }
}
