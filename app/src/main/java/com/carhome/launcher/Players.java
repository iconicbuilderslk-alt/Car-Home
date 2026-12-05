package com.carhome.launcher;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The music players installed on this device, and starting the one the user chose. */
public final class Players {

    public static final class Player {
        public final String pkg;
        public final String name;

        Player(String pkg, String name) {
            this.pkg = pkg;
            this.name = name;
        }
    }

    private Players() {
    }

    /** Apps that play music: those with a media service, music apps, and apps that open audio files. */
    public static List<Player> find(Context c) {
        PackageManager pm = c.getPackageManager();
        Set<String> pkgs = new LinkedHashSet<String>();
        try {
            for (ResolveInfo r : pm.queryIntentServices(new Intent("android.media.browse.MediaBrowserService"), 0)) {
                pkgs.add(r.serviceInfo.packageName);
            }
        } catch (Exception ignored) {
        }
        try {
            Intent music = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC);
            for (ResolveInfo r : pm.queryIntentActivities(music, 0)) pkgs.add(r.activityInfo.packageName);
        } catch (Exception ignored) {
        }
        try {
            Intent audio = new Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("file:///sdcard/a.mp3"), "audio/mpeg");
            for (ResolveInfo r : pm.queryIntentActivities(audio, 0)) pkgs.add(r.activityInfo.packageName);
        } catch (Exception ignored) {
        }
        for (String p : AppRepository.MUSIC_PACKAGES) pkgs.add(p);
        pkgs.add("com.google.android.youtube");

        List<Player> out = new ArrayList<Player>();
        for (String p : pkgs) {
            if (p.equals(c.getPackageName()) || p.startsWith("com.android.chrome") || p.contains("documentsui")
                    || p.contains(".files") || pm.getLaunchIntentForPackage(p) == null) {
                continue;
            }
            String name = AppRepository.appName(c, p);
            if (name != null) out.add(new Player(p, name));
        }
        Collections.sort(out, new Comparator<Player>() {
            @Override
            public int compare(Player a, Player b) {
                return a.name.compareToIgnoreCase(b.name);
            }
        });
        return out;
    }

    public static boolean installed(Context c, String pkg) {
        return pkg != null && pkg.length() > 0 && c.getPackageManager().getLaunchIntentForPackage(pkg) != null;
    }

    /**
     * Starts music in the chosen app: through its media session if Car Home can see it,
     * otherwise with a Play button press sent only to that app. If nothing plays after
     * a moment (the app needs a song picked first), the app is opened.
     */
    public static void start(final Context context, final String pkg) {
        final Context c = context.getApplicationContext();
        Sessions.pauseOthers(pkg);
        if (Sessions.play(pkg)) return;
        sendPlay(c, pkg);
        final long asked = SystemClock.elapsedRealtime();
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
                boolean playing = (am != null && am.isMusicActive()) || (MediaState.playing && pkg.equals(MediaState.sourcePackage));
                if (playing || SystemClock.elapsedRealtime() - asked > 10000) return;
                Intent open = c.getPackageManager().getLaunchIntentForPackage(pkg);
                if (open == null) return;
                try {
                    c.startActivity(open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    Toast.makeText(c, L.t("Choose a song to play"), Toast.LENGTH_SHORT).show();
                } catch (Exception ignored) {
                }
            }
        }, 2500);
    }

    private static void sendPlay(Context c, String pkg) {
        long now = SystemClock.uptimeMillis();
        for (int action : new int[]{KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP}) {
            Intent i = new Intent(Intent.ACTION_MEDIA_BUTTON).setPackage(pkg);
            i.putExtra(Intent.EXTRA_KEY_EVENT, new KeyEvent(now, now, action, KeyEvent.KEYCODE_MEDIA_PLAY, 0));
            try {
                c.sendBroadcast(i);
            } catch (Exception ignored) {
            }
        }
    }
}
