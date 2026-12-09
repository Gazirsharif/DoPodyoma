package kz.sleep.podyom;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class AlertActivity extends Activity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(0xFFC62E3E);
        getWindow().setNavigationBarColor(0xFFC62E3E);

        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        l.setBackgroundColor(0xFFC62E3E);
        int p = dp(28);
        l.setPadding(p, p, p, p);

        TextView title = new TextView(this);
        title.setText("Пора спать");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 48);
        title.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        title.setGravity(Gravity.CENTER);
        l.addView(title);

        TextView msg = new TextView(this);
        msg.setText("До подъёма " + Scheduler.left(this, System.currentTimeMillis())
                + ".\nСледующий сигнал — через " + Prefs.get(this, "step") + " мин.");
        msg.setTextColor(0xFFFFFFFF);
        msg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        msg.setGravity(Gravity.CENTER);
        msg.setPadding(0, dp(16), 0, dp(28));
        l.addView(msg);

        Button ok = new Button(this);
        ok.setText("Я понял");
        ok.setAllCaps(false);
        ok.setTextColor(0xFF0B1026);
        ok.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        GradientDrawable d = new GradientDrawable();
        d.setColor(0xFFFFFFFF);
        d.setCornerRadius(dp(14));
        ok.setBackground(d);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(60));
        ok.setLayoutParams(lp);
        ok.setOnClickListener(v -> {
            Scheduler.dismiss(this);
            finish();
        });
        l.addView(ok);

        setContentView(l);
    }

    int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
