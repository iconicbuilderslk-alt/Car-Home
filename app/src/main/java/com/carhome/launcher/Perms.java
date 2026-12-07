package com.carhome.launcher;

import android.Manifest;
import android.app.Activity;
import android.app.role.RoleManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;

/** The permissions Car Home asks for on first start, each with a plain reason. */
public final class Perms {

    public static final String HOME = "home";
    public static final String LOCATION = "location";
    public static final String NEARBY = "nearby";
    public static final String NOTIFY = "notify";
    public static final String MEDIA = "media";
    public static final String OVERLAY = "overlay";
    public static final String SYSTEM = "system";
    public static final String BUTTONS = "buttons";

    public static final String[] ALL = {HOME, BUTTONS, LOCATION, MEDIA, OVERLAY, NOTIFY, NEARBY, SYSTEM};

    public static final int REQUEST_LOCATION = 31;
    public static final int REQUEST_NEARBY = 32;
    public static final int REQUEST_NOTIFY = 33;
    public static final int REQUEST_HOME = 34;

    private Perms() {
    }

    public static String title(String id) {
        switch (id) {
            case HOME:
                return "Default home app";
            case LOCATION:
                return "Location";
            case NEARBY:
                return "Nearby devices (Bluetooth)";
            case NOTIFY:
                return "Notifications";
            case MEDIA:
                return "Notification access";
            case OVERLAY:
                return "Display over other apps";
            case BUTTONS:
                return "Back and Home buttons";
            default:
                return "Modify system settings";
        }
    }

    public static String reason(String id) {
        switch (id) {
            case HOME:
                return "Opens Car Home when the car starts and when you press Home";
            case LOCATION:
                return "Speedometer, speed alert, video lock and local weather";
            case NEARBY:
                return "Shows your phone's Bluetooth connection in Quick controls";
            case NOTIFY:
                return "Licence, insurance and oil-change reminders";
            case MEDIA:
                return "Shows the song and controls from every music app";
            case OVERLAY:
                return "Driving mode: media panel floating over the map";
            case BUTTONS:
                return "Big Back and Home buttons over every app (in Accessibility)";
            default:
                return "Brightness slider in Quick controls";
        }
    }

    public static int icon(String id) {
        switch (id) {
            case HOME:
                return R.drawable.ic_home;
            case LOCATION:
                return R.drawable.ic_speed;
            case NEARBY:
                return R.drawable.ic_bt;
            case NOTIFY:
                return R.drawable.ic_bell;
            case MEDIA:
                return R.drawable.ic_music;
            case OVERLAY:
                return R.drawable.ic_nav;
            case BUTTONS:
                return R.drawable.ic_back;
            default:
                return R.drawable.ic_brightness;
        }
    }

    public static boolean granted(Context c, String id) {
        switch (id) {
            case HOME:
                if (Build.VERSION.SDK_INT >= 29) {
                    RoleManager rm = (RoleManager) c.getSystemService(Context.ROLE_SERVICE);
                    return rm != null && rm.isRoleHeld(RoleManager.ROLE_HOME);
                }
                // Older Android: is Car Home what the Home key opens?
                android.content.pm.ResolveInfo r = c.getPackageManager().resolveActivity(
                        new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY);
                return r != null && r.activityInfo != null && c.getPackageName().equals(r.activityInfo.packageName);
            case LOCATION:
                return Speed.allowed(c);
            case NEARBY:
                return Build.VERSION.SDK_INT < 31
                        || c.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
            case NOTIFY:
                return Build.VERSION.SDK_INT < 33
                        || c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
            case MEDIA:
                return MediaControl.hasAccess(c);
            case OVERLAY:
                return DrivingOverlay.canShow(c);
            case BUTTONS:
                return NavButtons.enabled(c);
            default:
                return Settings.System.canWrite(c);
        }
    }

    public static int grantedCount(Context c) {
        int n = 0;
        for (String id : ALL) {
            if (granted(c, id)) n++;
        }
        return n;
    }

    public static void ask(Activity a, String id) {
        try {
            switch (id) {
                case HOME:
                    RoleManager rm = Build.VERSION.SDK_INT >= 29 ? (RoleManager) a.getSystemService(Context.ROLE_SERVICE) : null;
                    if (Build.VERSION.SDK_INT >= 29 && rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) {
                        a.startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME), REQUEST_HOME);
                    } else {
                        a.startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
                    }
                    break;
                case LOCATION:
                    a.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION}, REQUEST_LOCATION);
                    break;
                case NEARBY:
                    if (Build.VERSION.SDK_INT >= 31) {
                        a.requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, REQUEST_NEARBY);
                    }
                    break;
                case NOTIFY:
                    if (Build.VERSION.SDK_INT >= 33) {
                        a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFY);
                    }
                    break;
                case MEDIA:
                    MediaControl.explainAccess(a);
                    break;
                case OVERLAY:
                    DrivingOverlay.askPermission(a);
                    break;
                case BUTTONS:
                    Toast.makeText(a, L.t("Find “Car Home Back and Home buttons” and turn it on"), Toast.LENGTH_LONG).show();
                    a.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                    break;
                default:
                    a.startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                            Uri.parse("package:" + a.getPackageName())));
                    break;
            }
        } catch (Exception e) {
            // The system refused twice already, or the screen is missing: open the app's own settings page
            try {
                a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + a.getPackageName())));
            } catch (Exception e2) {
                Toast.makeText(a, R.string.cannot_open, Toast.LENGTH_SHORT).show();
            }
        }
    }
}
