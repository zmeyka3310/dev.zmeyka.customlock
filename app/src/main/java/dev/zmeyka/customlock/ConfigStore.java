package dev.zmeyka.customlock;

import android.content.Context;
import android.content.SharedPreferences;

/** Device-protected preference storage shared by the activity and provider. */
final class ConfigStore {
    private static final String PREFS_NAME = "settings";

    static final String KEY_REPLACE_BLANKS_WITH_REPEATS = ConfigContract.COL_REPLACE_BLANKS_WITH_REPEATS;
    static final String KEY_HIDE_PIN_EXTRAS = ConfigContract.COL_HIDE_PIN_EXTRAS;
    static final String KEY_HIDE_LOCK_SHORTCUTS = ConfigContract.COL_HIDE_LOCK_SHORTCUTS;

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

    private ConfigStore() {
    }
}
