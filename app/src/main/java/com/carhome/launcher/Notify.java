package com.carhome.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

/** Notification builder that works on every Android version Car Home supports (7.0 and newer). */
final class Notify {

    private Notify() {
    }

    /** Makes the channel on Android 8+, and sets the matching priority on Android 7. */
    @SuppressWarnings("deprecation")
    static Notification.Builder builder(Context c, String channel, String name, boolean quiet) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            NotificationChannel ch = new NotificationChannel(channel, name,
                    quiet ? NotificationManager.IMPORTANCE_MIN : NotificationManager.IMPORTANCE_DEFAULT);
            if (quiet) ch.setShowBadge(false);
            if (nm != null) nm.createNotificationChannel(ch);
            return new Notification.Builder(c, channel);
        }
        return new Notification.Builder(c).setPriority(quiet ? Notification.PRIORITY_MIN : Notification.PRIORITY_DEFAULT);
    }
}
