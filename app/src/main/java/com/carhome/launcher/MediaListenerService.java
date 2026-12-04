package com.carhome.launcher;

import android.app.Notification;
import android.os.Build;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/**
 * Runs in the background once the user allows "Notification access".
 * - Lets us read what any app is playing (ZLink, G Connect, local players).
 * - Notices when a map app starts navigating, to switch on driving mode.
 * Nothing from notifications is stored or sent anywhere.
 */
public class MediaListenerService extends NotificationListenerService {

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        if (Build.VERSION.SDK_INT >= 21) {
            Sessions.start(this);
        }
    }

    @Override
    public void onListenerDisconnected() {
        if (Build.VERSION.SDK_INT >= 21) {
            Sessions.stop();
        }
        super.onListenerDisconnected();
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (isNavigation(sbn)) {
            DrivingOverlay.onNavigation(getApplicationContext());
        }
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        if (isNavigation(sbn)) {
            DrivingOverlay.onNavigationEnded(getApplicationContext());
        }
    }

    /** A map app showing an ongoing notification = turn-by-turn navigation is running. */
    private static boolean isNavigation(StatusBarNotification sbn) {
        if (sbn == null || !AppRepository.isNav(sbn.getPackageName())) return false;
        Notification n = sbn.getNotification();
        return n != null && (n.flags & Notification.FLAG_ONGOING_EVENT) != 0;
    }
}
