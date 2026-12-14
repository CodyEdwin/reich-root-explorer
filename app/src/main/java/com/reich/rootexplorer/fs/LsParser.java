package com.reich.rootexplorer.fs;

import com.reich.rootexplorer.util.Humanize;
import com.reich.rootexplorer.util.Paths;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Parser for Android toybox `ls -la` output.
 *
 * Toybox emits an ISO timestamp which makes the format pleasantly stable:
 *
 *   drwxrws--- 2 u0_a446 media_rw 3452 2026-12-10 17:34 AirLink
 *   lrwxrwxrwx 1 root    root      21 2026-12-13 22:00 link -> /data/stuff
 *
 * Filenames may contain spaces, so the split is limited to 8 columns and the
 * remainder becomes the name. Newlines inside names are not representable in a
 * line-based protocol; those extremely rare entries are skipped rather than
 * being shown with a wrong path.
 */
public final class LsParser {

    private static final SimpleDateFormat ISO =
            new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
    private static final SimpleDateFormat ISO_DAY =
            new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    private static final SimpleDateFormat MONTH_TIME =
            new SimpleDateFormat("MMM d HH:mm", Locale.US);
    private static final SimpleDateFormat MONTH_YEAR =
            new SimpleDateFormat("MMM d yyyy", Locale.US);

    private LsParser() {
    }

    public static List<FileEntry> parse(String output, String parentPath) {
        List<FileEntry> result = new ArrayList<>();
        if (output == null) {
            return result;
        }
        String parent = Paths.normalize(parentPath);
        for (String raw : output.split("\n", -1)) {
            FileEntry entry = parseLine(raw, parent);
            if (entry != null) {
                result.add(entry);
            }
        }
        return result;
    }

    /** Returns null for headers, totals, "." / ".." and error lines. */
    public static FileEntry parseLine(String raw, String parentPath) {
        if (raw == null) {
            return null;
        }
        String line = raw.trim();
        if (line.isEmpty() || line.startsWith("total ") || line.startsWith("ls:")) {
            return null;
        }
        String[] parts = line.split("\\s+", 8);
        if (parts.length < 8) {
            return null;
        }
        String modeString = parts[0];
        if (modeString.length() < 10) {
            return null;
        }
        // Some ls builds append an ACL marker to the mode.
        if (modeString.endsWith("+") || modeString.endsWith(".")) {
            modeString = modeString.substring(0, modeString.length() - 1);
        }
        char type = modeString.charAt(0);
        if ("-dlcbps".indexOf(type) < 0) {
            return null;
        }
        String name = parts[7];
        if (name.isEmpty() || ".".equals(name) || "..".equals(name)) {
            return null;
        }
        if (name.indexOf('\r') >= 0) {
            name = name.replace("\r", "");
        }
        boolean symlink = type == 'l';
        String linkTarget = null;
        if (symlink) {
            int arrow = name.lastIndexOf(" -> ");
            if (arrow > 0) {
                linkTarget = name.substring(arrow + 4);
                name = name.substring(0, arrow);
            }
        }
        long size;
        try {
            size = Long.parseLong(parts[4]);
        } catch (NumberFormatException e) {
            size = -1L;
        }
        long modified = parseDate(parts[5] + " " + parts[6]);
        int mode = Humanize.typeBitsFromMode(modeString) | Humanize.modeFromRwx(modeString);
        boolean directory = type == 'd';
        String path = Paths.join(parentPath, name);
        return new FileEntry(
                path,
                directory,
                symlink,
                linkTarget,
                directory ? -1L : size,
                modified,
                mode,
                parts[2],
                parts[3],
                null,
                typeLabel(type)
        );
    }

    static long parseDate(String text) {
        String t = text.trim().replaceAll("\\s+", " ");
        String[] patterns = {"yyyy-MM-dd HH:mm", "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd"};
        for (String pattern : patterns) {
            try {
                SimpleDateFormat f = new SimpleDateFormat(pattern, Locale.US);
                f.setLenient(false);
                Date date = f.parse(t);
                if (date != null) {
                    return date.getTime();
                }
            } catch (Exception ignored) {
            }
        }
        // macOS / busybox style, useful when testing the parser on a desktop.
        try {
            SimpleDateFormat f = t.contains(":") ? MONTH_TIME : MONTH_YEAR;
            f.setLenient(false);
            Date date = f.parse(t);
            if (date != null) {
                if (!t.contains(":")) {
                    return date.getTime();
                }
                // "Jan 2 14:03" has no year: assume the current year.
                java.util.Calendar cal = java.util.Calendar.getInstance();
                cal.setTime(date);
                cal.set(java.util.Calendar.YEAR, java.util.Calendar.getInstance().get(java.util.Calendar.YEAR));
                return cal.getTimeInMillis();
            }
        } catch (Exception ignored) {
        }
        return 0L;
    }

    static String typeLabel(char type) {
        switch (type) {
            case 'd': return "directory";
            case 'l': return "symbolic link";
            case 'c': return "character device";
            case 'b': return "block device";
            case 'p': return "FIFO";
            case 's': return "socket";
            default: return "regular file";
        }
    }
}
