package com.jarvis;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import java.util.Calendar;

public class Reminder extends BroadcastReceiver {
    // Change your timings here (24-hour clock)
    static final String[][] PLAN = {
        {"08:00", "Good morning sir. Time to wake up."},
        {"08:30", "Time for your bath, sir."},
        {"10:00", "Study block one. Focus, sir."},
        {"10:45", "Drink water, sir."},
        {"11:30", "Drink water, sir."},
        {"12:00", "Great job sir. Take a 20 minute break."},
        {"12:20", "Study block two starts now."},
        {"13:05", "Drink water, sir."},
        {"13:50", "Drink water, sir."},
        {"14:20", "Great job sir. Lunch time."},
        {"15:00", "Study block three starts now."},
        {"15:45", "Drink water, sir."},
        {"16:30", "Drink water, sir."},
        {"17:00", "Excellent sir. Six hours completed."}
    };

    static void scheduleAll(Context c) {
        for (int i = 0; i < PLAN.length; i++) set(c, i);
    }

    static void set(Context c, int i) {
        String[] t = PLAN[i][0].split(":");
        Calendar when = Calendar.getInstance();
        when.set(Calendar.HOUR_OF_DAY, Integer.parseInt(t[0]));
        when.set(Calendar.MINUTE, Integer.parseInt(t[1]));
        when.set(Calendar.SECOND, 0);
        when.set(Calendar.MILLISECOND, 0);
        if (when.getTimeInMillis() <= System.currentTimeMillis()) when.add(Calendar.DATE, 1);

        PendingIntent p = PendingIntent.getBroadcast(c, i,
                new Intent(c, Reminder.class).putExtra("i", i),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when.getTimeInMillis(), p);
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when.getTimeInMillis(), p);
        }
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        int i = intent.getIntExtra("i", -1);
        if (i < 0 || i >= PLAN.length) {
            scheduleAll(c);
            return;
        }
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(
                "plan", "Jarvis reminders", NotificationManager.IMPORTANCE_HIGH));
        PendingIntent open = PendingIntent.getActivity(c, 0,
                new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        nm.notify(i, new Notification.Builder(c, "plan")
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("Jarvis")
                .setContentText(PLAN[i][1])
                .setContentIntent(open)
                .setAutoCancel(true)
                .build());
        set(c, i);
    }
}
