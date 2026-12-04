package com.carhome.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.IBinder;

/**
 * Background service. Runs as a low-priority foreground service so Android does not
 * kill the launcher, restarts itself if stopped, and keeps the app list up to date
 * when apps are installed, updated or removed.
 */
public class LauncherService extends Service {

    public static final String ACTION_APPS_CHANGED = "com.carhome.launcher.APPS_CHANGED";
    private static final String CHANNEL_ID = "carhome_background";
    private static final int NOTIFICATION_ID = 1001;

    private BroadcastReceiver packageReceiver;

    /** Safe to call any time; starts the service if it is not running. */
    public static void start(Context context) {
        Intent intent = new Intent(context, LauncherService.class);
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
        } catch (Exception ignored) {
            // Some heavily customised head-unit ROMs block this; the home screen still works.
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        startForeground(NOTIFICATION_ID, buildNotification());

        packageReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                AppRepository.invalidate();
                warmCache();
                Intent changed = new Intent(ACTION_APPS_CHANGED);
                changed.setPackage(getPackageName());
                sendBroadcast(changed);
            }
        };
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_PACKAGE_ADDED);
        filter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        filter.addAction(Intent.ACTION_PACKAGE_CHANGED);
        filter.addAction(Intent.ACTION_PACKAGE_REPLACED);
        filter.addDataScheme("package");
        registerReceiver(packageReceiver, filter);

        warmCache();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Required after every startForegroundService() call on Android 8+.
        startForeground(NOTIFICATION_ID, buildNotification());
        return START_STICKY;
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        super.onTaskRemoved(rootIntent);
        start(getApplicationContext());
    }

    @Override
    public void onDestroy() {
        if (packageReceiver != null) {
            try {
                unregisterReceiver(packageReceiver);
            } catch (Exception ignored) {
            }
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void warmCache() {
        final Context app = getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                AppRepository.getApps(app);
            }
        }, "carhome-apps").start();
    }

    @SuppressWarnings("deprecation")
    private Notification buildNotification() {
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, getString(R.string.bg_channel), NotificationManager.IMPORTANCE_MIN);
            channel.setShowBadge(false);
            if (nm != null) {
                nm.createNotificationChannel(channel);
            }
            builder = new Notification.Builder(this, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(this);
        }

        Intent open = new Intent(this, HomeActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        int piFlags = Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, piFlags);

        builder.setSmallIcon(R.drawable.ic_stat_car)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getString(R.string.bg_running))
                .setOngoing(true)
                .setContentIntent(pi);

        if (Build.VERSION.SDK_INT >= 16) {
            builder.setPriority(Notification.PRIORITY_MIN);
            return builder.build();
        }
        return builder.getNotification();
    }
}
