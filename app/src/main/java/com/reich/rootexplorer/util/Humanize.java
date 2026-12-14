package com.reich.rootexplorer.util;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/** Human-readable sizes, dates, durations and Unix modes. */
public final class Humanize {

    private static final ThreadLocal<SimpleDateFormat> DATE =
            ThreadLocal.withInitial(() -> new SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.US));
    private static final ThreadLocal<SimpleDateFormat> SHORT_DATE =
            ThreadLocal.withInitial(() -> new SimpleDateFormat("MMM d", Locale.US));

    private Humanize() {
    }

    public static String bytes(long bytes) {
        if (bytes < 0) {
            return "—";
        }
        if (bytes < 1024L) {
            return bytes + " B";
        }
        double value = bytes;
        String[] units = {"KB", "MB", "GB", "TB", "PB"};
        int unit = -1;
        do {
            value /= 1024.0;
            unit++;
        } while (value >= 1024.0 && unit < units.length - 1);
        if (value >= 100) {
            return String.format(Locale.US, "%.0f %s", value, units[unit]);
        }
        if (value >= 10) {
            return String.format(Locale.US, "%.1f %s", value, units[unit]);
        }
        return String.format(Locale.US, "%.2f %s", value, units[unit]);
    }

    public static String date(long millis) {
        if (millis <= 0) {
            return "—";
        }
        return DATE.get().format(new Date(millis));
    }

    public static String shortDate(long millis) {
        if (millis <= 0) {
            return "—";
        }
        return SHORT_DATE.get().format(new Date(millis));
    }

    /**
     * Friendlier than a full timestamp for dense list rows: "now", "12m",
     * "3h", "Yesterday", then a short date.
     */
    public static String relativeTime(long millis) {
        if (millis <= 0) {
            return "—";
        }
        long now = System.currentTimeMillis();
        long delta = now - millis;
        if (delta < 0) {
            return shortDate(millis);
        }
        long minutes = TimeUnit.MILLISECONDS.toMinutes(delta);
        if (minutes < 1) {
            return "now";
        }
        if (minutes < 60) {
            return minutes + "m";
        }
        long hours = TimeUnit.MINUTES.toHours(minutes);
        if (hours < 24) {
            return hours + "h";
        }
        long days = TimeUnit.HOURS.toDays(hours);
        if (days == 1) {
            return "Yesterday";
        }
        if (days < 7) {
            return days + "d";
        }
        return shortDate(millis);
    }

    public static String duration(long millis) {
        long seconds = Math.max(0, millis / 1000);
        if (seconds < 60) {
            return seconds + "s";
        }
        long minutes = seconds / 60;
        long rem = seconds % 60;
        return minutes + "m " + rem + "s";
    }

    /** "drwxr-xr-x" → the permission bits (no type bits). */
    public static int modeFromRwx(String rwx) {
        if (rwx == null || rwx.length() < 10) {
            return -1;
        }
        int mode = 0;
        int[] bits = {0400, 0200, 0100, 0040, 0020, 0010, 0004, 0002, 0001};
        for (int i = 0; i < 9; i++) {
            char c = rwx.charAt(i + 1);
            if (c != '-' && c != ' ') {
                mode |= bits[i];
            }
        }
        char ownerExec = rwx.length() > 3 ? rwx.charAt(3) : '-';
        char groupExec = rwx.length() > 6 ? rwx.charAt(6) : '-';
        char otherExec = rwx.length() > 9 ? rwx.charAt(9) : '-';
        if (ownerExec == 's' || ownerExec == 'S') {
            mode |= 04000;
        }
        if (groupExec == 's' || groupExec == 'S') {
            mode |= 02000;
        }
        if (otherExec == 't' || otherExec == 'T') {
            mode |= 01000;
        }
        return mode;
    }

    public static int typeBitsFromMode(String modeString) {
        if (modeString == null || modeString.isEmpty()) {
            return 0;
        }
        switch (modeString.charAt(0)) {
            case 'd': return 0040000;
            case 'l': return 0120000;
            case 'c': return 0020000;
            case 'b': return 0060000;
            case 'p': return 0010000;
            case 's': return 0140000;
            default: return 0100000;
        }
    }

    public static String rwx(int mode) {
        if (mode < 0) {
            return "—";
        }
        char[] out = new char[9];
        int[] bits = {0400, 0200, 0100, 0040, 0020, 0010, 0004, 0002, 0001};
        char[] chars = {'r', 'w', 'x', 'r', 'w', 'x', 'r', 'w', 'x'};
        for (int i = 0; i < 9; i++) {
            out[i] = (mode & bits[i]) != 0 ? chars[i] : '-';
        }
        // setuid / setgid / sticky replace the x slots, exactly like ls.
        if ((mode & 04000) != 0) {
            out[2] = out[2] == 'x' ? 's' : 'S';
        }
        if ((mode & 02000) != 0) {
            out[5] = out[5] == 'x' ? 's' : 'S';
        }
        if ((mode & 01000) != 0) {
            out[8] = out[8] == 'x' ? 't' : 'T';
        }
        return new String(out);
    }

    /** Four-digit octal, e.g. 0755, 0644, 1777. */
    public static String octal(int mode) {
        if (mode < 0) {
            return "—";
        }
        return String.format(Locale.US, "%04o", mode & 07777);
    }

    /** Accepts 644, 0644, 0755 or 7777. Returns -1 when invalid. */
    public static int parseOctal(String text) {
        if (text == null) {
            return -1;
        }
        String t = text.trim();
        if (t.startsWith("0o") || t.startsWith("0O")) {
            t = t.substring(2);
        }
        if (t.isEmpty() || t.length() > 4) {
            return -1;
        }
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c < '0' || c > '7') {
                return -1;
            }
        }
        int value = Integer.parseInt(t, 8);
        return value <= 07777 ? value : -1;
    }

    /** One-line "rwxr-xr-x · 0755" summary. */
    public static String modeSummary(int mode) {
        if (mode < 0) {
            return "—";
        }
        return rwx(mode) + " · " + octal(mode);
    }

    public static String orDash(String value) {
        return value == null || value.isEmpty() ? "—" : value;
    }
}
