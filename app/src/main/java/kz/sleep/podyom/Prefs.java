package kz.sleep.podyom;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {

    static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("cfg", Context.MODE_PRIVATE);
    }

    static int def(String key) {
        switch (key) {
            case "wakeH": return 7;
            case "wakeM": return 0;
            case "startH": return 1;
            case "startM": return 15;
            case "endH": return 3;
            case "endM": return 0;
            case "step": return 30;
            default: return 0;
        }
    }

    static int get(Context c, String key) {
        return sp(c).getInt(key, def(key));
    }

    static void put(Context c, String key, int value) {
        sp(c).edit().putInt(key, value).apply();
    }

    static boolean enabled(Context c) {
        return sp(c).getBoolean("enabled", false);
    }

    static void setEnabled(Context c, boolean value) {
        sp(c).edit().putBoolean("enabled", value).apply();
    }

    static long skipUntil(Context c) {
        return sp(c).getLong("skip", 0L);
    }

    static void setSkipUntil(Context c, long value) {
        sp(c).edit().putLong("skip", value).apply();
    }
}
