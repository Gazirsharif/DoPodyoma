package kz.sleep.podyom;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    static final int BG = 0xFF0B1026;
    static final int CARD = 0xFF141B3D;
    static final int BTN = 0xFF2A3470;
    static final int RED = 0xFF8E2433;
    static final int INK = 0xFFE8ECFF;
    static final int DIM = 0xFF8F98C9;
    static final int OK = 0xFF5FE3A1;
    static final int MID = 0xFFFFC24A;
    static final int BAD = 0xFFFF5D6C;
    static final int[] STEPS = {5, 10, 15, 20, 30, 45, 60};

    final Handler handler = new Handler(Looper.getMainLooper());
    final SimpleDateFormat fmt = new SimpleDateFormat("HH:mm", Locale.getDefault());

    TextView nowTv;
    TextView bigTv;
    TextView secTv;
    TextView msgTv;
    TextView nextTv;
    Button wakeBtn;
    Button startBtn;
    Button endBtn;
    Button stepBtn;
    Button nightBtn;
    Button offBtn;
    Switch sw;
    boolean syncing = false;

    final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            refresh();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(BG);
        sv.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(32));
        sv.addView(root);

        nowTv = tv("", 15, DIM);
        root.addView(nowTv);

        TextView lbl = tv("до подъёма осталось", 16, DIM);
        lbl.setGravity(Gravity.CENTER);
        lbl.setPadding(0, dp(28), 0, 0);
        root.addView(lbl);

        bigTv = tv("--:--", 92, OK);
        bigTv.setGravity(Gravity.CENTER);
        bigTv.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        bigTv.setIncludeFontPadding(false);
        root.addView(bigTv);

        secTv = tv("00 сек", 20, DIM);
        secTv.setGravity(Gravity.CENTER);
        root.addView(secTv);

        msgTv = tv("", 18, INK);
        msgTv.setGravity(Gravity.CENTER);
        msgTv.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        msgTv.setPadding(0, dp(14), 0, dp(8));
        root.addView(msgTv);

        LinearLayout c1 = card();
        c1.addView(title("Сигналы ко сну"));

        sw = new Switch(this);
        sw.setTextColor(INK);
        sw.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        sw.setPadding(0, dp(12), 0, dp(12));
        sw.setChecked(Prefs.enabled(this));
        sw.setOnCheckedChangeListener((v, on) -> {
            if (syncing) {
                return;
            }
            Prefs.setEnabled(this, on);
            Prefs.setSkipUntil(this, 0L);
            Scheduler.schedule(this);
            refresh();
        });
        c1.addView(sw);

        startBtn = button("", BTN, v -> pick("startH", "startM"));
        c1.addView(startBtn);
        endBtn = button("", BTN, v -> pick("endH", "endM"));
        c1.addView(endBtn);
        stepBtn = button("", BTN, v -> pickStep());
        c1.addView(stepBtn);

        nextTv = tv("", 15, DIM);
        nextTv.setPadding(0, dp(12), 0, 0);
        c1.addView(nextTv);

        nightBtn = button("", BTN, v -> {
            if (Prefs.skipUntil(this) > System.currentTimeMillis()) {
                Scheduler.resumeTonight(this);
            } else {
                Scheduler.sleepTonight(this);
            }
            refresh();
        });
        c1.addView(nightBtn);

        c1.addView(button("Проверить сигнал", BTN, v -> Scheduler.notifyNow(this)));

        offBtn = button("Отключить все сигналы", RED, v -> {
            Scheduler.disableAll(this);
            refresh();
        });
        c1.addView(offBtn);
        root.addView(c1);

        LinearLayout c2 = card();
        c2.addView(title("Подъём утром"));
        TextView wakeHint = tv("Нужно только для отсчёта «сколько осталось спать». Будить не будет — для этого обычный будильник.", 14, DIM);
        wakeHint.setPadding(0, dp(6), 0, 0);
        c2.addView(wakeHint);
        wakeBtn = button("", BTN, v -> pick("wakeH", "wakeM"));
        c2.addView(wakeBtn);
        root.addView(c2);

        LinearLayout c3 = card();
        c3.addView(title("Чтобы сигналы работали на Redmi"));
        TextView hint = tv("В настройках приложения включи:\n"
                + "• Автозапуск\n"
                + "• Контроль активности → Нет ограничений\n"
                + "• Уведомления → разрешить, со звуком\n"
                + "• Другие разрешения → Всплывающие окна в фоне и На экране блокировки", 15, DIM);
        hint.setPadding(0, dp(8), 0, 0);
        c3.addView(hint);
        c3.addView(button("Открыть настройки приложения", BTN, v -> {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        }));
        root.addView(c3);

        setContentView(sv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
        Scheduler.schedule(this);
        handler.post(ticker);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
    }

    void pick(String hk, String mk) {
        new TimePickerDialog(this, (v, hh, mm) -> {
            Prefs.put(this, hk, hh);
            Prefs.put(this, mk, mm);
            Scheduler.schedule(this);
            refresh();
        }, Prefs.get(this, hk), Prefs.get(this, mk), true).show();
    }

    void pickStep() {
        String[] names = new String[STEPS.length];
        for (int i = 0; i < STEPS.length; i++) {
            names[i] = STEPS[i] + " мин";
        }
        new AlertDialog.Builder(this)
                .setTitle("Сигнал каждые")
                .setItems(names, (d, which) -> {
                    Prefs.put(this, "step", STEPS[which]);
                    Scheduler.schedule(this);
                    refresh();
                })
                .show();
    }

    String hm(String hk, String mk) {
        return Scheduler.two(Prefs.get(this, hk)) + ":" + Scheduler.two(Prefs.get(this, mk));
    }

    void refresh() {
        long now = System.currentTimeMillis();
        long w = Scheduler.nextWake(this, now);
        long ms = w - now;
        long min = ms / 60000L;
        long h = min / 60L;
        long m = min % 60L;
        long s = (ms / 1000L) % 60L;

        nowTv.setText("сейчас " + fmt.format(new Date(now)) + "   ·   подъём в " + fmt.format(new Date(w)));
        bigTv.setText(h + ":" + Scheduler.two(m));
        secTv.setText(Scheduler.two(s) + " сек");

        long sleepMin = Math.max(0L, min - 15L);
        double ratio = sleepMin / 450.0;
        int color;
        String msg;
        if (ratio >= 1.15) {
            color = OK;
            msg = "Времени ещё много. Но телефон лучше отложить заранее.";
        } else if (ratio >= 1.0) {
            color = OK;
            msg = "Самое время ложиться — успеешь выспаться.";
        } else if (ratio >= 0.8) {
            color = MID;
            msg = "Уже меньше нормы. Положи телефон и спи.";
        } else {
            color = BAD;
            msg = "Сна будет мало. Каждые 10 минут сейчас — это завтрашняя усталость.";
        }
        bigTv.setTextColor(color);
        msgTv.setText(msg);

        boolean on = Prefs.enabled(this);
        boolean skipped = Prefs.skipUntil(this) > now;
        int step = Prefs.get(this, "step");

        syncing = true;
        if (sw.isChecked() != on) {
            sw.setChecked(on);
        }
        syncing = false;
        sw.setText("Сигнал каждые " + step + " мин");

        wakeBtn.setText("Время подъёма: " + hm("wakeH", "wakeM"));
        startBtn.setText("Сигналы с: " + hm("startH", "startM"));
        endBtn.setText("Сигналы до: " + hm("endH", "endM"));
        stepBtn.setText("Интервал: " + step + " мин");

        nightBtn.setVisibility(on ? View.VISIBLE : View.GONE);
        offBtn.setVisibility(on ? View.VISIBLE : View.GONE);
        nightBtn.setText(skipped ? "Вернуть сигналы на эту ночь" : "Я сплю — без сигналов до утра");

        if (!on) {
            nextTv.setText("Сигналы выключены");
        } else {
            long t = Scheduler.nextSignal(this, now);
            String txt = t < 0 ? "Нет запланированных сигналов"
                    : "Следующий сигнал: " + fmt.format(new Date(t));
            if (skipped) {
                txt += "\nНа эту ночь сигналы выключены — ты спишь";
            }
            nextTv.setText(txt);
        }
    }

    TextView tv(String text, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        return t;
    }

    TextView title(String text) {
        TextView t = tv(text, 18, INK);
        t.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        return t;
    }

    LinearLayout card() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(18), dp(18), dp(18), dp(18));
        GradientDrawable d = new GradientDrawable();
        d.setColor(CARD);
        d.setCornerRadius(dp(20));
        l.setBackground(d);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(18);
        l.setLayoutParams(lp);
        return l;
    }

    Button button(String text, int bg, View.OnClickListener click) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setAllCaps(false);
        btn.setTextColor(INK);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        GradientDrawable d = new GradientDrawable();
        d.setColor(bg);
        d.setCornerRadius(dp(14));
        btn.setBackground(d);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        btn.setMinHeight(dp(52));
        btn.setPadding(dp(12), dp(10), dp(12), dp(10));
        btn.setLayoutParams(lp);
        btn.setOnClickListener(click);
        return btn;
    }

    int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
