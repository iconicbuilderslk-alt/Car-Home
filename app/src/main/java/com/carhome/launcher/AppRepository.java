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

/**
 * Loads and caches every launchable app on the device.
 * The background service keeps this cache warm so the drawer opens instantly.
 */
public final class AppRepository {

    private static final Object LOCK = new Object();
    private static List<AppInfo> cache;

    private AppRepository() {
    }

    /** Returns all launchable apps, sorted by name. Slow the first time: call off the UI thread. */
    public static List<AppInfo> getApps(Context context) {
        synchronized (LOCK) {
            if (cache == null) {
                cache = load(context.getApplicationContext());
            }
            return new ArrayList<AppInfo>(cache);
        }
    }

    /** Returns the cached list, or null if it has not been loaded yet. Safe on the UI thread. */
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
            if (ai == null || self.equals(ai.packageName)) {
                continue;
            }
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

    /** Launches an app by component. Returns false (and shows a message) if it fails. */
    public static boolean launch(Context context, ComponentName component) {
        if (component == null) {
            return false;
        }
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

    /** Launches the first installed package from the list. */
    public static boolean launchFirstInstalled(Context context, String[] packages) {
        PackageManager pm = context.getPackageManager();
        for (String pkg : packages) {
            Intent intent;
            try {
                intent = pm.getLaunchIntentForPackage(pkg);
            } catch (Exception e) {
                intent = null;
            }
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                try {
                    context.startActivity(intent);
                    return true;
                } catch (Exception ignored) {
                }
            }
        }
        return false;
    }

    /** Label of a saved component, or null if the app is no longer installed. */
    public static String labelOf(Context context, String key) {
        ComponentName cn = key == null ? null : ComponentName.unflattenFromString(key);
        if (cn == null) {
            return null;
        }
        PackageManager pm = context.getPackageManager();
        try {
            ActivityInfo ai = pm.getActivityInfo(cn, 0);
            CharSequence l = ai.loadLabel(pm);
            return l == null ? cn.getPackageName() : l.toString();
        } catch (Exception e) {
            return null;
        }
    }
}
