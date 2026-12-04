package com.carhome.launcher;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.KeyEvent;
import android.widget.Toast;

/** Play / pause / skip for whatever app is playing, plus volume and permission helpers. */
public final class MediaControl {

    public static final String LISTENER_CLASS = "com.carhome.launcher.MediaListenerService";

    private MediaControl() {
    }

    public static void playPause(Context c) {
        if (Build.VERSION.SDK_INT >= 21 && Sessions.playPause()) return;
        key(c, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
    }

    public static void next(Context c) {
        if (Build.VERSION.SDK_INT >= 21 && Sessions.next()) return;
        key(c, KeyEvent.KEYCODE_MEDIA_NEXT);
    }

    public static void previous(Context c) {
        if (Build.VERSION.SDK_INT >= 21 && Sessions.previous()) return;
        key(c, KeyEvent.KEYCODE_MEDIA_PREVIOUS);
    }

    /** Sends a media button press, the way a steering-wheel button would. */
    private static void key(Context c, int code) {
        long now = SystemClock.uptimeMillis();
        KeyEvent down = new KeyEvent(now, now, KeyEvent.ACTION_DOWN, code, 0);
        KeyEvent up = new KeyEvent(now, now, KeyEvent.ACTION_UP, code, 0);
        AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        if (Build.VERSION.SDK_INT >= 19 && am != null) {
            am.dispatchMediaKeyEvent(down);
            am.dispatchMediaKeyEvent(up);
        } else {
            Intent i = new Intent(Intent.ACTION_MEDIA_BUTTON);
            i.putExtra(Intent.EXTRA_KEY_EVENT, down);
            c.sendOrderedBroadcast(i, null);
            Intent j = new Intent(Intent.ACTION_MEDIA_BUTTON);
            j.putExtra(Intent.EXTRA_KEY_EVENT, up);
            c.sendOrderedBroadcast(j, null);
        }
    }

    public static void volume(Context c, boolean up) {
        AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        if (am != null) {
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                    up ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI);
        }
    }

    // ------------------------------------------------------------------ media access permission

    /** True when the user allowed "Notification access", which lets us see every app's music. */
    public static boolean hasAccess(Context c) {
        if (Build.VERSION.SDK_INT < 21) return false;
        String list = Settings.Secure.getString(c.getContentResolver(), "enabled_notification_listeners");
        if (list == null) return false;
        String me = new ComponentName(c, LISTENER_CLASS).flattenToString();
        for (String s : list.split(":")) {
            if (s.equals(me)) return true;
        }
        return false;
    }

    public static void askAccess(Context c) {
        Intent i = new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS");
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            c.startActivity(i);
            Toast.makeText(c, R.string.access_hint, Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(c, R.string.access_missing, Toast.LENGTH_LONG).show();
        }
    }
}
