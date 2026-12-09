package kz.sleep.podyom;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;

import java.util.Calendar;
import java.util.Locale;

public class Scheduler {

    static final long DAY = 24L * 3600L * 1000L;
    static final String ACTION_FIRE = "kz.sleep.podyom.FIRE";
    static final String ACTION_DISMISS = "kz.sleep.podyom.DISMISS";
    static final String CHANNEL = "sleep_alarm_v1";
    static final int NOTIFY_ID = 1;

    static long at(long base, int h, int m, int dayOffset) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(base);
        c.add(Calendar.DAY_OF_YEAR, dayOffset);
        c.set(Calendar.HOUR_OF_DAY, h);
        c.set(Calendar.MINUTE, m);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    static long step(Context c) {
        int min = Prefs.get(c, "step");
        if (min < 1) {
            min = 30;
        }
        return min * 60L * 1000L;
    }

    static long nextWake(Context c, long now) {
        int h = Prefs.get(c, "wakeH");
        int m = Prefs.get(c, "wakeM");
        long w = at(now, h, m, 0);
        if (w <= now) {
            w = at(now, h, m, 1);
        }
        return w;
    }

    static long nextSignal(Context c, long now) {
        int sh = Prefs.get(c, "startH");
        int sm = Prefs.get(c, "startM");
        int eh = Prefs.get(c, "endH");
        int em = Prefs.get(c, "endM");
        long st = step(c);
        long skip = Prefs.skipUntil(c);
        for (int d = -1; d <= 2; d++) {
            long s = at(now, sh, sm, d);
            long e = at(now, eh, em, d);
            if (e <= s) {
                e += DAY;
            }
            for (long t = s; t <= e; t += st) {
                if (t > now && t >= skip) {
                    return t;
                }
            }
        }
        return -1L;
    }

    static long windowEnd(Context c, long now) {
        int sh = Prefs.get(c, "startH");
        int sm = Prefs.get(c, "startM");
        int eh = Prefs.get(c, "endH");
        int em = Prefs.get(c, "endM");
        for (int d = -1; d <= 2; d++) {
            long s = at(now, sh, sm, d);
            long e = at(now, eh, em, d);
            if (e <= s) {
                e += DAY;
            }
            if (e >= now) {
                return e;
            }
        }
        return now + DAY;
    }

    static String two(long v) {
        return String.format(Locale.US, "%02d", v);
    }

    static String left(Context c, long now) {
        long min = (nextWake(c, now) - now) / 60000L;
        return (min / 60L) + " ч " + two(min % 60L) + " мин";
    }

    static PendingIntent firePi(Context c) {
        Intent i = new Intent(c, AlarmReceiver.class).setAction(ACTION_FIRE);
        return PendingIntent.getBroadcast(c, 1, i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static PendingIntent dismissPi(Context c) {
        Intent i = new Intent(c, AlarmReceiver.class).setAction(ACTION_DISMISS);
        return PendingIntent.getBroadcast(c, 3, i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static void schedule(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = firePi(c);
        am.cancel(pi);
        if (!Prefs.enabled(c)) {
            return;
        }
        long t = nextSignal(c, System.currentTimeMillis());
        if (t < 0) {
            return;
        }
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi);
        } else {
            PendingIntent show = PendingIntent.getActivity(c, 2,
                    new Intent(c, MainActivity.class),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(t, show), pi);
        }
    }

    static void dismiss(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        nm.cancel(NOTIFY_ID);
    }

    static void sleepTonight(Context c) {
        long now = System.currentTimeMillis();
        Prefs.setSkipUntil(c, windowEnd(c, now) + 1000L);
        dismiss(c);
        schedule(c);
    }

    static void resumeTonight(Context c) {
        Prefs.setSkipUntil(c, 0L);
        schedule(c);
    }

    static void disableAll(Context c) {
        Prefs.setEnabled(c, false);
        Prefs.setSkipUntil(c, 0L);
        dismiss(c);
        schedule(c);
    }

    static void ensureChannel(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm.getNotificationChannel(CHANNEL) != null) {
            return;
        }
        NotificationChannel ch = new NotificationChannel(CHANNEL, "Сигнал ко сну",
                NotificationManager.IMPORTANCE_HIGH);
        Uri sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (sound == null) {
            sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        }
        AudioAttributes aa = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        ch.setSound(sound, aa);
        ch.enableVibration(true);
        ch.setVibrationPattern(new long[]{0, 600, 300, 600, 300, 600});
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(ch);
    }

    static void notifyNow(Context c) {
        ensureChannel(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        String text = "До подъёма " + left(c, System.currentTimeMillis()) + ". Положи телефон.";

        Intent full = new Intent(c, AlertActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent fullPi = PendingIntent.getActivity(c, 4, full,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Notification.Action okAction = new Notification.Action.Builder(
                Icon.createWithResource(c, android.R.drawable.ic_lock_idle_alarm),
                "Я понял", dismissPi(c)).build();

        Notification n = new Notification.Builder(c, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Пора спать")
                .setContentText(text)
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setFullScreenIntent(fullPi, true)
                .setContentIntent(fullPi)
                .setAutoCancel(true)
                .addAction(okAction)
                .build();
        n.flags |= Notification.FLAG_INSISTENT;
        nm.notify(NOTIFY_ID, n);
    }
}
