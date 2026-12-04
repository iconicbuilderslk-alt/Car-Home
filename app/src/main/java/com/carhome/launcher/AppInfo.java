package com.carhome.launcher;

import android.content.ComponentName;
import android.graphics.drawable.Drawable;

/** One launchable app shown in the drawer, dock or a tile. */
public class AppInfo {
    public final String label;
    public final ComponentName component;
    public final Drawable icon;

    public AppInfo(String label, ComponentName component, Drawable icon) {
        this.label = label;
        this.component = component;
        this.icon = icon;
    }

    /** Stable key used to save this app in preferences. */
    public String key() {
        return component.flattenToString();
    }
}
