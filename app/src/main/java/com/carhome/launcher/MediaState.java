package com.carhome.launcher;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.util.ArrayList;
import java.util.List;

/** What is playing right now, in any app. Filled in by {@link Sessions}. */
public final class MediaState {

    public interface Listener {
        void onMediaChanged();
    }

    public static String title;
    public static String artist;
    public static String source;      // name of the app that is playing
    public static String sourcePackage;
    public static Bitmap art;
    public static boolean playing;
    public static boolean active;     // some app has a media session
    public static long position = -1; // ms
    public static long duration = -1; // ms
    public static long positionTime;  // SystemClock.elapsedRealtime() when position was read
    public static float speed = 1f;

    private static final List<Listener> LISTENERS = new ArrayList<Listener>();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private MediaState() {
    }

    public static void add(Listener l) {
        if (!LISTENERS.contains(l)) LISTENERS.add(l);
    }

    public static void remove(Listener l) {
        LISTENERS.remove(l);
    }

    public static void clear() {
        title = null;
        artist = null;
        source = null;
        sourcePackage = null;
        art = null;
        playing = false;
        active = false;
        position = -1;
        duration = -1;
    }

    /** Tells every screen to redraw its media panel (always on the main thread). */
    public static void changed() {
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                for (Listener l : new ArrayList<Listener>(LISTENERS)) {
                    l.onMediaChanged();
                }
            }
        });
    }

    /** 0..1 progress through the track, or -1 when unknown. */
    public static float progress() {
        if (duration <= 0 || position < 0) return -1f;
        long pos = position;
        if (playing) {
            pos += (long) ((SystemClock.elapsedRealtime() - positionTime) * speed);
        }
        float f = pos / (float) duration;
        return f < 0 ? 0 : (f > 1 ? 1 : f);
    }

    public static String time(long ms) {
        if (ms < 0) return "";
        long s = ms / 1000;
        return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
    }

    public static long currentPosition() {
        if (position < 0) return -1;
        return playing ? position + (long) ((SystemClock.elapsedRealtime() - positionTime) * speed) : position;
    }
}
