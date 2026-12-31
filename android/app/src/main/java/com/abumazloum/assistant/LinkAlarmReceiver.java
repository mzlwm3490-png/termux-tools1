package com.abumazloum.assistant;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import androidx.core.app.NotificationCompat;

public class LinkAlarmReceiver extends BroadcastReceiver {
    private static final String CHANNEL = "link_alarms";

    private static PendingIntent pending(Context c, int id, String url, String note) {
        Intent i = new Intent(c, LinkAlarmReceiver.class);
        i.setAction("com.abumazloum.assistant.OPEN_LINK");
        i.putExtra("id", id);
        i.putExtra("url", url);
        i.putExtra("note", note);
        return PendingIntent.getBroadcast(c, id, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void arm(Context c, int id, String url, long at, String note) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = pending(c, id, url, note);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }

    public static void disarm(Context c, int id) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(pending(c, id, "", ""));
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action) || "android.intent.action.MY_PACKAGE_REPLACED".equals(action)) {
            LinkAlarmStore.rearmAll(c);
            return;
        }
        int id = intent.getIntExtra("id", 0);
        String url = intent.getStringExtra("url");
        String note = intent.getStringExtra("note");
        LinkAlarmStore.remove(c, id);
        if (url == null || url.isEmpty()) return;

        Intent view = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        view.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        // 1) Open the link directly (works outside the app once "display over other apps" is allowed).
        try {
            c.startActivity(view);
        } catch (Exception ignored) {
        }

        // 2) Also post a notification that opens it, in case Android blocked the direct open.
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "فتح الروابط", NotificationManager.IMPORTANCE_HIGH));
        }
        PendingIntent open = PendingIntent.getActivity(c, id, view,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder b = new NotificationCompat.Builder(c, CHANNEL)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("مساعد أبو مظلوم")
                .setContentText(note != null && !note.isEmpty() ? note : "فتحت الرابط: " + url)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(open)
                .setFullScreenIntent(open, true);
        try {
            nm.notify(id, b.build());
        } catch (SecurityException ignored) {
        }
    }
}
