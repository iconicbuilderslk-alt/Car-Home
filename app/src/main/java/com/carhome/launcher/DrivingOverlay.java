package com.carhome.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.Toast;

/**
 * Driving mode. When a map app is navigating, a media panel floats on the driver side,
 * on top of the map. The map keeps the rest of the screen (the passenger side).
 * Needs the "Display over other apps" permission.
 */
public final class DrivingOverlay {

    private static View shown;
    private static int ownScreens;      // Car Home screens on display right now
    private static boolean pending;     // a map was just opened from Car Home
    private static boolean dismissed;   // the driver closed the panel during this trip

    /** Call from onResume of every Car Home screen: the panel never covers our own screens. */
    public static void enterApp(Context c) {
        ownScreens++;
        hide(c);
        VideoLock.hide(c);
    }

    /** True while one of Car Home's own screens is on display. */
    public static boolean ownScreenShowing() {
        return ownScreens > 0;
    }

    /** Call from onPause of every Car Home screen. */
    public static void leaveApp(Context c) {
        if (ownScreens > 0) ownScreens--;
        if (pending && ownScreens == 0) {
            pending = false;
            show(c);
        }
    }

    /** A map app was opened from a Car Home shortcut: show the panel once our screen is gone. */
    public static void afterMapLaunch() {
        pending = true;
        dismissed = false;
    }

    /** The map app is navigating (seen from its notification). */
    public static void onNavigation(Context c) {
        if (!dismissed) show(c);
    }

    /** Navigation finished. */
    public static void onNavigationEnded(Context c) {
        dismissed = false;
        hide(c);
    }

    private DrivingOverlay() {
    }

    public static boolean canShow(Context c) {
        return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(c);
    }

    public static void askPermission(Activity a) {
        if (Build.VERSION.SDK_INT < 23) return;
        Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + a.getPackageName()));
        try {
            a.startActivity(i);
            Toast.makeText(a, R.string.overlay_hint, Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(a, R.string.overlay_missing, Toast.LENGTH_LONG).show();
        }
    }

    @SuppressWarnings("deprecation")
    public static void show(Context context) {
        final Context app = context.getApplicationContext();
        if (shown != null || ownScreens > 0 || !Prefs.on(app, Prefs.DRIVE) || !canShow(app)) return;
        Ui.init(app);
        Palette p = Palette.get(app, true); // solid panel: readable over the map
        boolean right = !"left".equals(Prefs.get(app, Prefs.SIDE));

        MediaPanel panel = new MediaPanel(app, p, MediaPanel.OVERLAY, false, new MediaPanel.SimpleHost() {
            @Override
            public void onExpand() {
                Intent i = new Intent(app, MediaActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                safeStart(app, i);
            }

            @Override
            public void onHome() {
                hide(app);
                Intent i = new Intent(app, HomeActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                safeStart(app, i);
            }

            @Override
            public void onClose() {
                dismissed = true;
                hide(app);
            }
        });
        FrameLayout root = new FrameLayout(app);
        int pad = Ui.dp(10);
        root.setPadding(pad, pad, pad, pad);
        root.addView(panel.view, new FrameLayout.LayoutParams(-1, -1));

        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                Ui.dp(310), WindowManager.LayoutParams.MATCH_PARENT, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | (right ? Gravity.RIGHT : Gravity.LEFT);
        WindowManager wm = (WindowManager) app.getSystemService(Context.WINDOW_SERVICE);
        try {
            wm.addView(root, lp);
            shown = root;
        } catch (Exception e) {
            shown = null;
        }
    }

    public static void hide(Context context) {
        if (shown == null) return;
        WindowManager wm = (WindowManager) context.getApplicationContext().getSystemService(Context.WINDOW_SERVICE);
        try {
            wm.removeView(shown);
        } catch (Exception ignored) {
        }
        shown = null;
    }

    private static void safeStart(Context c, Intent i) {
        try {
            c.startActivity(i);
        } catch (Exception ignored) {
        }
    }
}
