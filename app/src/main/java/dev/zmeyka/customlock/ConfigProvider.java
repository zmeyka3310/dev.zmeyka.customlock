package dev.zmeyka.customlock;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

/** Read-only bridge so the SystemUI hook can read the app's preferences. */
public final class ConfigProvider extends ContentProvider {
    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
            String[] selectionArgs, String sortOrder) {
        Context context = getContext();
        if (context == null) {
            return null;
        }
        SharedPreferences prefs = ConfigStore.prefs(context);
        MatrixCursor cursor = new MatrixCursor(ConfigContract.COLUMNS, 1);
        cursor.addRow(new Object[] {
                prefs.getBoolean(ConfigStore.KEY_REPLACE_BLANKS_WITH_REPEATS, false) ? 1 : 0,
                prefs.getBoolean(ConfigStore.KEY_HIDE_PIN_EXTRAS, false) ? 1 : 0,
                prefs.getBoolean(ConfigStore.KEY_HIDE_LOCK_SHORTCUTS, false) ? 1 : 0,
                prefs.getBoolean(ConfigStore.KEY_FORCE_SPECIFIC_BLANKS, false) ? 1 : 0,
                prefs.getInt(ConfigStore.KEY_BLANK_CELL_1, 9),
                prefs.getInt(ConfigStore.KEY_BLANK_CELL_2, 11),
                prefs.getBoolean(ConfigStore.KEY_HIDE_LOCK_ICON, false) ? 1 : 0
        });
        return cursor;
    }

    @Override
    public String getType(Uri uri) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}
