package dev.zmeyka.customlock;

import android.content.Context;
import android.content.SharedPreferences;

/** Device-protected preference storage shared by the activity and provider. */
final class ConfigStore {
    private static final String PREFS_NAME = "settings";

    static final String KEY_REPLACE_BLANKS_WITH_REPEATS = ConfigContract.COL_REPLACE_BLANKS_WITH_REPEATS;
    static final String KEY_HIDE_PIN_EXTRAS = ConfigContract.COL_HIDE_PIN_EXTRAS;
    static final String KEY_HIDE_LOCK_SHORTCUTS = ConfigContract.COL_HIDE_LOCK_SHORTCUTS;
    static final String KEY_FORCE_SPECIFIC_BLANKS = ConfigContract.COL_FORCE_SPECIFIC_BLANKS;
    static final String KEY_BLANK_CELL_1 = ConfigContract.COL_BLANK_CELL_1;
    static final String KEY_BLANK_CELL_2 = ConfigContract.COL_BLANK_CELL_2;
    static final String KEY_HIDE_LOCK_ICON = ConfigContract.COL_HIDE_LOCK_ICON;
    static final String KEY_HIDE_FROM_LAUNCHER = "hide_from_launcher";

    static SharedPreferences prefs(Context context) {
        Context deviceContext = context.createDeviceProtectedStorageContext();
        return deviceContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    static boolean getBoolean(Context context, String key) {
        return prefs(context).getBoolean(key, false);
    }

    static void setBoolean(Context context, String key, boolean value) {
        prefs(context).edit().putBoolean(key, value).apply();
    }

    static int getInt(Context context, String key, int defaultValue) {
        return prefs(context).getInt(key, defaultValue);
    }

    static void setInt(Context context, String key, int value) {
        prefs(context).edit().putInt(key, value).apply();
    }

    private ConfigStore() {
    }
}
