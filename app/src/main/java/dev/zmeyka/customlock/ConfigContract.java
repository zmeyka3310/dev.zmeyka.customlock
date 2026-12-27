package dev.zmeyka.customlock;

import android.net.Uri;

/** Shared names for the module settings provider. */
final class ConfigContract {
    static final String AUTHORITY = "dev.zmeyka.customlock.settings";
    static final Uri CONTENT_URI = Uri.parse("content://" + AUTHORITY + "/config");

    static final String COL_REPLACE_BLANKS_WITH_REPEATS = "replace_blanks_with_repeats";
    static final String COL_HIDE_PIN_EXTRAS = "hide_pin_extras";
    static final String COL_HIDE_LOCK_SHORTCUTS = "hide_lock_shortcuts";
    static final String COL_FORCE_SPECIFIC_BLANKS = "force_specific_blanks";
    static final String COL_BLANK_CELL_1 = "blank_cell_1";
    static final String COL_BLANK_CELL_2 = "blank_cell_2";
    static final String COL_HIDE_LOCK_ICON = "hide_lock_icon";

    static final String[] COLUMNS = {
            COL_REPLACE_BLANKS_WITH_REPEATS,
            COL_HIDE_PIN_EXTRAS,
            COL_HIDE_LOCK_SHORTCUTS,
            COL_FORCE_SPECIFIC_BLANKS,
            COL_BLANK_CELL_1,
            COL_BLANK_CELL_2,
            COL_HIDE_LOCK_ICON
    };

    private ConfigContract() {
    }
}
