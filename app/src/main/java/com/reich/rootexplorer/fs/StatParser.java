package com.reich.rootexplorer.fs;

import com.reich.rootexplorer.util.Humanize;
import com.reich.rootexplorer.util.Paths;

/**
 * Parser for the stat command used by the properties sheet:
 *
 *   stat -c '%A|%s|%Y|%a|%U|%G|%C|%F|%n' -- PATH
 *
 * The filename is deliberately last so a path containing '|' still round-trips
 * (the split is limited to 9 fields). If toybox does not support %C on an older
 * Android build, the context comes back as '?' and is shown as unknown.
 */
public final class StatParser {

    private StatParser() {
    }

    public static FileEntry parse(String output, String requestedPath) {
        if (output == null) {
            return null;
        }
        String line = output.trim();
        if (line.isEmpty() || line.startsWith("stat:")) {
            return null;
        }
        String[] parts = line.split("\\|", 9);
        if (parts.length < 9) {
            return null;
        }
        String modeString = parts[0];
        long size;
        long modified;
        int mode;
        try {
            size = Long.parseLong(parts[1]);
        } catch (NumberFormatException e) {
            size = -1L;
        }
        try {
            modified = Long.parseLong(parts[2]) * 1000L;
        } catch (NumberFormatException e) {
            modified = 0L;
        }
        int parsedMode = Humanize.parseOctal(parts[3]);
        if (parsedMode >= 0) {
            // %a is permission-only; OR in the type bits from %A.
            mode = parsedMode | Humanize.typeBitsFromMode(modeString);
        } else {
            mode = Humanize.typeBitsFromMode(modeString) | Humanize.modeFromRwx(modeString);
        }
        String owner = normalize(parts[4]);
        String group = normalize(parts[5]);
        String selinux = normalize(parts[6]);
        String type = normalize(parts[7]);
        String path = parts[8].isEmpty() ? requestedPath : parts[8];
        boolean symlink = modeString.startsWith("l");
        boolean directory = modeString.startsWith("d");
        String target = null;
        if (symlink) {
            target = readlinkTarget(path);
        }
        return new FileEntry(path, directory, symlink, target,
                directory ? -1L : size, modified, mode, owner, group, selinux, type);
    }

    private static String normalize(String value) {
        if (value == null || value.isEmpty() || "?".equals(value)) {
            return null;
        }
        return value;
    }

    /**
     * Kept as a hook so RootFileSystem can fill the target with a separate
     * readlink call; this parser stays independent of process execution.
     */
    private static String readlinkTarget(String path) {
        return null;
    }

    /** Resolve a relative symlink target against its parent directory. */
    public static String resolveLink(String linkPath, String target) {
        if (target == null) {
            return null;
        }
        if (target.startsWith("/")) {
            return Paths.normalize(target);
        }
        return Paths.normalize(Paths.parent(linkPath) + "/" + target);
    }
}
