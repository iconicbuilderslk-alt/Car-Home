package com.carhome.launcher;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.widget.Toast;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Finds, caches and opens every app installed on the head unit. */
public final class AppRepository {

    public static final String[] NAV_PACKAGES = {
            "com.google.android.apps.maps", "com.waze", "com.google.android.apps.mapslite",
            "com.here.app.maps", "com.sygic.aura", "app.organicmaps", "net.osmand", "net.osmand.plus",
            "com.mapswithme.maps.pro", "ru.yandex.yandexnavi", "cz.aponia.bor3", "com.navitel"
    };
    public static final String[] MUSIC_PACKAGES = {
            "com.microntek.music", "com.syu.music", "com.spotify.music", "com.google.android.apps.youtube.music",
            "com.android.music", "com.maxmpz.audioplayer", "com.sec.android.app.music"
    };
    public static final String[] PHONE_PACKAGES = {
            "com.microntek.bluetooth", "com.syu.bt", "com.android.bluetooth.hfp", "com.android.dialer"
    };
    public static final String[] SUGGESTED_PACKAGES = {
            "com.google.android.youtube", "com.spotify.music", "com.waze", "com.google.android.apps.maps",
            "com.google.android.apps.youtube.music", "com.android.chrome"
    };

    /** Goes up by one whenever an app is installed, updated or removed. */
    public static volatile int version;

    private static final Object LOCK = new Object();
    private static List<AppInfo> cache;

    private AppRepository() {
    }

    /** All launchable apps, sorted by name. Slow the first time: call it off the main thread. */
    public static List<AppInfo> getApps(Context context) {
        synchronized (LOCK) {
            if (cache == null) {
                cache = load(context.getApplicationContext());
            }
            return new ArrayList<AppInfo>(cache);
        }
    }

    public static List<AppInfo> getCached() {
        synchronized (LOCK) {
            return cache == null ? null : new ArrayList<AppInfo>(cache);
        }
    }

    public static void invalidate() {
        synchronized (LOCK) {
            cache = null;
        }
    }

    private static List<AppInfo> load(Context context) {
        PackageManager pm = context.getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN);
        main.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> resolved;
        try {
            resolved = pm.queryIntentActivities(main, 0);
        } catch (Exception e) {
            resolved = new ArrayList<ResolveInfo>();
        }
        String self = context.getPackageName();
        List<AppInfo> out = new ArrayList<AppInfo>();
        for (ResolveInfo ri : resolved) {
            ActivityInfo ai = ri.activityInfo;
            if (ai == null || self.equals(ai.packageName)) continue;
            CharSequence label = null;
            Drawable icon;
            try {
                label = ri.loadLabel(pm);
            } catch (Exception ignored) {
            }
            try {
                icon = ri.loadIcon(pm);
            } catch (Exception e) {
                icon = pm.getDefaultActivityIcon();
            }
            String name = (label == null || label.length() == 0) ? ai.packageName : label.toString();
            out.add(new AppInfo(name, new ComponentName(ai.packageName, ai.name), icon));
        }
        final Collator collator = Collator.getInstance();
        Collections.sort(out, new Comparator<AppInfo>() {
            @Override
            public int compare(AppInfo a, AppInfo b) {
                return collator.compare(a.label, b.label);
            }
        });
        return out;
    }

    public static boolean isNav(String packageName) {
        for (String p : NAV_PACKAGES) {
            if (p.equals(packageName)) return true;
        }
        return false;
    }

    /** Opens an app. Returns false (and says so) if it can't be opened. */
    public static boolean launch(Context context, ComponentName component) {
        if (component == null) return false;
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        intent.setComponent(component);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try {
            context.startActivity(intent);
            return true;
        } catch (Exception e) {
            Toast.makeText(context, R.string.cannot_open, Toast.LENGTH_SHORT).show();
            return false;
        }
    }

    public static ComponentName component(String key) {
        if (key == null || key.length() == 0 || Prefs.ALL_APPS.equals(key)) return null;
        return ComponentName.unflattenFromString(key);
    }

    /** Name of a saved app, or null if it is no longer installed. */
    public static String labelOf(Context context, String key) {
        ComponentName cn = component(key);
        if (cn == null) return null;
        PackageManager pm = context.getPackageManager();
        try {
            ActivityInfo ai = pm.getActivityInfo(cn, 0);
            CharSequence l = ai.loadLabel(pm);
            return l == null ? cn.getPackageName() : l.toString();
        } catch (Exception e) {
            return null;
        }
    }

    public static Drawable iconOf(Context context, String key) {
        ComponentName cn = component(key);
        if (cn == null) return null;
        try {
            return context.getPackageManager().getActivityIcon(cn);
        } catch (Exception e) {
            return null;
        }
    }

    public static String appName(Context context, String packageName) {
        if (packageName == null) return null;
        PackageManager pm = context.getPackageManager();
        try {
            return pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString();
        } catch (Exception e) {
            return null;
        }
    }
}
