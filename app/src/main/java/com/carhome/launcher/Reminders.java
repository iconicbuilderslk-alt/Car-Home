package com.carhome.launcher;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import java.util.Calendar;

/** Revenue licence, insurance and oil-change dates, with a notice a week before each is due. */
public final class Reminders {

    public static final String[] KEYS = {"rem_licence", "rem_insurance", "rem_oil"};
    public static final String[] NAMES = {"Revenue licence", "Insurance", "Oil change"};
    private static final String CHANNEL = "reminders";
    private static final String LAST_DAY = "rem_notified_day";

    private Reminders() {
    }

    /** Whole days from today until the date (negative = overdue). */
    public static int daysUntil(long millis) {
        Calendar a = Calendar.getInstance();
        Calendar b = Calendar.getInstance();
        b.setTimeInMillis(millis);
        for (Calendar x : new Calendar[]{a, b}) {
            x.set(Calendar.HOUR_OF_DAY, 12);
            x.set(Calendar.MINUTE, 0);
            x.set(Calendar.SECOND, 0);
            x.set(Calendar.MILLISECOND, 0);
        }
        return Math.round((b.getTimeInMillis() - a.getTimeInMillis()) / 86400000f);
    }

    /** The most urgent reminder due within 7 days, or null. */
    public static String dueText(Context c) {
        if (!Prefs.on(c, Prefs.REMIND)) return null;
        String km = Odo.dueText(c);
        if (km != null) return km;
        String best = null;
        int bestDays = Integer.MAX_VALUE;
        for (int i = 0; i < KEYS.length; i++) {
            long when = Prefs.getLong(c, KEYS[i]);
            if (when == 0) continue;
            int d = daysUntil(when);
            if (d <= 7 && d < bestDays) {
                bestDays = d;
                String name = L.t(NAMES[i]);
                if (d < 0) {
                    best = name + " · " + L.t("overdue by") + " " + (-d) + " " + L.t(d == -1 ? "day" : "days");
                } else if (d == 0) {
                    best = name + " · " + L.t("due today");
                } else {
                    best = name + " · " + L.t("due in") + " " + d + " " + L.t(d == 1 ? "day" : "days");
                }
            }
        }
        return best;
    }

    /** At most one notification a day while something is due. */
    public static void notifyIfDue(Context c) {
        String text = dueText(c);
        if (text == null) return;
        int today = Calendar.getInstance().get(Calendar.DAY_OF_YEAR);
        if (Prefs.number(c, LAST_DAY, -1) == today) return;
        if (Build.VERSION.SDK_INT >= 33
                && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        nm.createNotificationChannel(new NotificationChannel(CHANNEL, L.t("Car reminders"),
                NotificationManager.IMPORTANCE_DEFAULT));
        Intent open = new Intent(c, SettingsActivity.class).putExtra(SettingsActivity.EXTRA_SECTION, "remind")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent pi = PendingIntent.getActivity(c, 7, open, PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_bell)
                .setContentTitle(L.t("Car reminder"))
                .setContentText(text)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build();
        nm.notify(42, n);
        Prefs.setQuiet(c, LAST_DAY, String.valueOf(today));
    }
}
