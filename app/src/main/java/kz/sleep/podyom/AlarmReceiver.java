package kz.sleep.podyom;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context c, Intent intent) {
        String action = intent.getAction();

        if (Scheduler.ACTION_SLEEP.equals(action)) {
            Scheduler.goToSleep(c);
            return;
        }

        if (Scheduler.ACTION_FIRE.equals(action)) {
            if (Prefs.enabled(c) && System.currentTimeMillis() >= Prefs.skipUntil(c)) {
                Scheduler.notifyNow(c);
            }
            Scheduler.schedule(c);
            return;
        }

        Scheduler.schedule(c);
    }
}
