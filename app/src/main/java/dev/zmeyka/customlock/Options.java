package dev.zmeyka.customlock;

import android.content.Context;
import android.database.Cursor;
import android.os.SystemClock;

/** Cached snapshot of the user's settings, read through the module provider. */
final class Options {
    private static final long CACHE_TTL_MS = 1000L;
    private static final Options DEFAULTS = new Options(false, false, false, false, 9, 11, false);

    private static volatile Options cached = DEFAULTS;
    private static volatile long lastQueryAt = -1L;

    final boolean replaceBlanksWithRepeats;
    final boolean hidePinExtras;
    final boolean hideLockShortcuts;
    final boolean forceSpecificBlanks;
    final int blankCell1;
    final int blankCell2;
    final boolean hideLockIcon;

    private Options(boolean replaceBlanksWithRepeats, boolean hidePinExtras,
            boolean hideLockShortcuts, boolean forceSpecificBlanks,
            int blankCell1, int blankCell2, boolean hideLockIcon) {
        this.replaceBlanksWithRepeats = replaceBlanksWithRepeats;
        this.hidePinExtras = hidePinExtras;
        this.hideLockShortcuts = hideLockShortcuts;
        this.forceSpecificBlanks = forceSpecificBlanks;
        this.blankCell1 = blankCell1;
        this.blankCell2 = blankCell2;
        this.hideLockIcon = hideLockIcon;
    }

    static Options get(Context context) {
        long now = SystemClock.elapsedRealtime();
        if (lastQueryAt >= 0L && now - lastQueryAt < CACHE_TTL_MS) {
            return cached;
        }

        Options fresh = query(context);
        lastQueryAt = now;
        if (fresh != null) {
            cached = fresh;
        }
        return cached;
    }

    private static Options query(Context context) {
        Cursor cursor = null;
        try {
            cursor = context.getContentResolver().query(
                    ConfigContract.CONTENT_URI,
                    ConfigContract.COLUMNS,
                    null,
                    null,
                    null);
            if (cursor != null && cursor.moveToFirst()) {
                return new Options(
                        cursor.getInt(0) != 0,
                        cursor.getInt(1) != 0,
                        cursor.getInt(2) != 0,
                        cursor.getInt(3) != 0,
                        cursor.getInt(4),
                        cursor.getInt(5),
                        cursor.getInt(6) != 0);
            }
        } catch (Throwable ignored) {
            // Fall back to the last cached value (or defaults).
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return null;
    }
}
