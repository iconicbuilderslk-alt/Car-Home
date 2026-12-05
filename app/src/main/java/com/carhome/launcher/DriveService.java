package com.carhome.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.IBinder;

/**
 * Only runs when the user turns on "Video lock while driving".
 * Watches speed in the background so a video app can be covered while the car moves.
 */
public class DriveService extends Service {

    private static final String CHANNEL = "drive";

    private final MediaState.Listener media = new MediaState.Listener() {
        @Override
        public void onMediaChanged() {
            VideoLock.check(DriveService.this);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        Ui.init(this);
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        NotificationChannel ch = new NotificationChannel(CHANNEL, L.t("Video lock"), NotificationManager.IMPORTANCE_MIN);
        ch.setShowBadge(false);
        if (nm != null) nm.createNotificationChannel(ch);
        PendingIntent pi = PendingIntent.getActivity(this, 3,
                new Intent(this, SettingsActivity.class).putExtra(SettingsActivity.EXTRA_SECTION, "speed"),
                PendingIntent.FLAG_IMMUTABLE);
        boolean lock = Prefs.on(this, Prefs.VLOCK);
        Notification n = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(lock ? R.drawable.ic_lock : R.drawable.ic_speed)
                .setContentTitle(L.t(lock ? "Video lock is on" : "Counting km for the oil change"))
                .setContentText(L.t(lock ? "Videos are hidden while the car is moving"
                        : "Car Home adds up the distance while you drive"))
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
        try {
            startForeground(5, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
        } catch (Exception e) {
            stopSelf();
            return;
        }
        Speed.start(this);
        MediaState.add(media);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_NOT_STICKY; // Car Home starts it again the next time it is on screen
    }

    @Override
    public void onDestroy() {
        Odo.flush(this);
        MediaState.remove(media);
        Speed.stop();
        VideoLock.hide(this);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
