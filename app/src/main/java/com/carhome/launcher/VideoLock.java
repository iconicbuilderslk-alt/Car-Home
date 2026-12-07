package com.carhome.launcher;

import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Video lock: while the car is moving, a video app's picture is covered so the driver is not
 * distracted. The sound keeps playing. "I'm a passenger" lifts it for 30 minutes.
 */
public final class VideoLock {

    public static final String[] VIDEO_PACKAGES = {
            "com.google.android.youtube", "org.videolan.vlc", "com.mxtech.videoplayer.ad", "com.mxtech.videoplayer.pro",
            "com.netflix.mediaclient", "com.amazon.avod.thirdpartyclient", "in.startv.hotstar",
            "com.google.android.videos", "com.google.android.apps.youtube.kids", "com.facebook.katana", "com.zhiliaoapp.musically"
    };

    private static View shown;
    private static long passengerUntil;
    private static long stoppedSince;

    private VideoLock() {
    }

    public static boolean isVideo(String pkg) {
        if (pkg == null) return false;
        for (String p : VIDEO_PACKAGES) {
            if (p.equals(pkg)) return true;
        }
        return false;
    }

    /** Starts or stops the background speed watch, as the setting and permissions allow. */
    public static void sync(Context c) {
        Intent i = new Intent(c, DriveService.class);
        boolean lock = Prefs.on(c, Prefs.VLOCK) && DrivingOverlay.canShow(c);
        if (Speed.allowed(c) && (lock || Odo.active(c))) {
            try {
                if (android.os.Build.VERSION.SDK_INT >= 26) {
                    c.startForegroundService(i);
                } else {
                    c.startService(i);
                }
            } catch (Exception ignored) {
                // not allowed from the background; it starts next time Car Home is on screen
            }
        } else {
            c.stopService(i);
        }
        if (!lock) hide(c);
    }

    /** Called on every speed reading and media change. */
    public static void check(Context c) {
        boolean lock = Prefs.on(c, Prefs.VLOCK) && MediaState.playing && isVideo(MediaState.sourcePackage)
                && SystemClock.elapsedRealtime() > passengerUntil
                && !DrivingOverlay.ownScreenShowing(); // only over the video app, never over Car Home
        if (lock && Speed.moving()) {
            stoppedSince = 0;
            show(c);
        } else if (shown != null) {
            if (!lock) {
                hide(c);
            } else if (Speed.kmh >= 0 && Speed.kmh < 5) {
                if (stoppedSince == 0) stoppedSince = SystemClock.elapsedRealtime();
                if (SystemClock.elapsedRealtime() - stoppedSince > 3000) hide(c); // stopped for 3 s
            }
        }
    }

    private static void show(final Context context) {
        if (shown != null || !DrivingOverlay.canShow(context)) return;
        final Context app = context.getApplicationContext();
        Ui.init(app);
        Palette p = Palette.get(app, true);
        LinearLayout box = Ui.col(app);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(0xF2050A14);
        ImageView lockIcon = Ui.icon(app, R.drawable.ic_lock, p.accent);
        box.addView(lockIcon, Ui.lpDp(72, 72));
        TextView title = Ui.text(app, L.t("Video hidden while driving"), 30, 0xFFFFFFFF, true);
        title.setGravity(Gravity.CENTER);
        box.addView(title, Ui.margins(Ui.lp(-2, -2), 0, 20, 0, 0));
        TextView sub = Ui.text(app, L.t("The sound keeps playing. The picture comes back when the car stops."), 17, 0xFFC9D2E0, false);
        sub.setGravity(Gravity.CENTER);
        box.addView(sub, Ui.margins(Ui.lp(-2, -2), 40, 12, 40, 0));
        box.addView(Ui.pill(app, p, 0, L.t("I'm a passenger"), p.panel2, p.text, 52, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                passengerUntil = SystemClock.elapsedRealtime() + 30 * 60 * 1000L;
                hide(app);
            }
        }), Ui.margins(Ui.lpDp(-2, 52), 0, 28, 0, 0));
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                android.os.Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        WindowManager wm = (WindowManager) app.getSystemService(Context.WINDOW_SERVICE);
        try {
            wm.addView(box, lp);
            shown = box;
        } catch (Exception e) {
            shown = null;
        }
    }

    public static void hide(Context c) {
        if (shown == null) return;
        WindowManager wm = (WindowManager) c.getApplicationContext().getSystemService(Context.WINDOW_SERVICE);
        try {
            wm.removeView(shown);
        } catch (Exception ignored) {
        }
        shown = null;
        stoppedSince = 0;
    }
}
