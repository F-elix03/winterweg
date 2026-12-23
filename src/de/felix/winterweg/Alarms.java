package de.felix.winterweg;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import java.util.Calendar;

/** Tägliche Erinnerung und Ende des Snacklust-Timers. */
public class Alarms extends BroadcastReceiver {
    static final String DAILY = "de.felix.winterweg.DAILY", TIMER = "de.felix.winterweg.TIMER";
    private static final int IMMUTABLE = 0x04000000;

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("app", Context.MODE_PRIVATE); }

    @Override public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        if (DAILY.equals(a)) {
            show(c, 1, "Wie lief dein Tag?", "Hak deine Ziele ab und geh ein Stück weiter Richtung Gipfel.");
            scheduleDaily(c);
        } else if (TIMER.equals(a)) {
            prefs(c).edit().remove("timer").apply();
            show(c, 2, "10 Minuten geschafft", "Ist die Lust auf den Snack noch da?");
        } else {
            scheduleDaily(c);
            long t = prefs(c).getLong("timer", 0);
            if (t > System.currentTimeMillis()) set(c, TIMER, t);
        }
    }

    static void setReminder(Context c, String hhmm) {
        prefs(c).edit().putString("rem", hhmm).apply();
        scheduleDaily(c);
    }

    static void scheduleDaily(Context c) {
        String r = prefs(c).getString("rem", "");
        if (!r.matches("([01]\\d|2[0-3]):[0-5]\\d")) { cancel(c, DAILY); return; }
        Calendar k = Calendar.getInstance();
        k.set(Calendar.HOUR_OF_DAY, Integer.parseInt(r.substring(0, 2)));
        k.set(Calendar.MINUTE, Integer.parseInt(r.substring(3)));
        k.set(Calendar.SECOND, 0);
        k.set(Calendar.MILLISECOND, 0);
        if (k.getTimeInMillis() <= System.currentTimeMillis()) k.add(Calendar.DATE, 1);
        set(c, DAILY, k.getTimeInMillis());
    }

    static void setTimer(Context c, long at) {
        if (at > System.currentTimeMillis()) {
            prefs(c).edit().putLong("timer", at).apply();
            set(c, TIMER, at);
        } else {
            prefs(c).edit().remove("timer").apply();
            cancel(c, TIMER);
            ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(2);
        }
    }

    private static PendingIntent intent(Context c, String action) {
        return PendingIntent.getBroadcast(c, 0, new Intent(c, Alarms.class).setAction(action),
                PendingIntent.FLAG_UPDATE_CURRENT | IMMUTABLE);
    }

    private static void set(Context c, String action, long at) {
        AlarmManager m = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        try {
            m.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent(c, action));
        } catch (SecurityException e) {
            m.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent(c, action));
        }
    }

    private static void cancel(Context c, String action) {
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).cancel(intent(c, action));
    }

    private static void show(Context c, int id, String title, String text) {
        NotificationManager n = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        String ch = id == 1 ? "daily" : "timer";
        n.createNotificationChannel(new NotificationChannel(ch, id == 1 ? "Tägliche Erinnerung" : "Snacklust-Timer", id == 1 ? 3 : 4));
        PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_UPDATE_CURRENT | IMMUTABLE);
        n.notify(id, new Notification.Builder(c, ch).setSmallIcon(R.drawable.notify).setColor(0xFFC9184F)
                .setContentTitle(title).setContentText(text).setContentIntent(open).setAutoCancel(true).build());
    }
}
