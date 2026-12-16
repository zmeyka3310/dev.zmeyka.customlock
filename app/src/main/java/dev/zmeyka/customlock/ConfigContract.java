package dev.zmeyka.customlock;

import android.net.Uri;

/** Shared names for the module settings provider. */
final class ConfigContract {
    static final String AUTHORITY = "dev.zmeyka.customlock.settings";
    static final Uri CONTENT_URI = Uri.parse("content://" + AUTHORITY + "/config");

    static final String COL_REPLACE_BLANKS_WITH_REPEATS = "replace_blanks_with_repeats";
    static final String COL_HIDE_PIN_EXTRAS = "hide_pin_extras";
    static final String COL_HIDE_LOCK_SHORTCUTS = "hide_lock_shortcuts";

    static final String[] COLUMNS = {
            COL_REPLACE_BLANKS_WITH_REPEATS,
            COL_HIDE_PIN_EXTRAS,
            COL_HIDE_LOCK_SHORTCUTS
    };

    private ConfigContract() {
    }
}
