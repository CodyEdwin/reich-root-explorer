package com.reich.rootexplorer.fs;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * /proc/mounts parser. Android exposes dozens of layered mounts (every app's
 * external data dir is a bind mount); the storage sheet keeps the first mount
 * for each path and lets the curated volume list drive the useful entries.
 */
public final class Mounts {

    private Mounts() {
    }

    public static List<MountPoint> parse(String content) {
        Map<String, MountPoint> byPath = new LinkedHashMap<>();
        if (content == null) {
            return new ArrayList<>();
        }
        for (String line : content.split("\n")) {
            MountPoint mount = parseLine(line);
            if (mount != null) {
                byPath.putIfAbsent(mount.path, mount);
            }
        }
        return new ArrayList<>(byPath.values());
    }

    public static MountPoint parseLine(String line) {
        if (line == null || line.isEmpty() || line.startsWith("#")) {
            return null;
        }
        String[] parts = line.split("\\s+");
        if (parts.length < 4) {
            return null;
        }
        return new MountPoint(unescape(parts[0]), unescape(parts[1]), parts[2], parts[3]);
    }

    /**
     * /proc/mounts escapes spaces, tabs and backslashes as octal. Mount points
     * with spaces are rare on Android but this keeps them readable.
     */
    static String unescape(String value) {
        if (value == null || value.indexOf('\\') < 0) {
            return value;
        }
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\\' && i + 3 < value.length()) {
                String oct = value.substring(i + 1, i + 4);
                try {
                    out.append((char) Integer.parseInt(oct, 8));
                    i += 3;
                    continue;
                } catch (NumberFormatException ignored) {
                }
            }
            out.append(c);
        }
        return out.toString();
    }

    /** True for the pseudo mounts that would clutter a user-facing volume list. */
    public static boolean isInteresting(MountPoint mount) {
        String path = mount.path;
        if (path == null || path.isEmpty()) {
            return false;
        }
        if (path.contains("/Android/data") || path.contains("/Android/obb")
                || path.contains("/mnt/user/") || path.contains("/mnt/installer/")
                || path.contains("/mnt/androidwritable/") || path.contains("/mnt/pass_through/")) {
            return false;
        }
        if ("proc".equals(mount.fsType) || "sysfs".equals(mount.fsType)
                || "devtmpfs".equals(mount.fsType) || "tmpfs".equals(mount.fsType)
                || "cgroup".equals(mount.fsType) || "binder".equals(mount.fsType)
                || "selinuxfs".equals(mount.fsType) || "debugfs".equals(mount.fsType)
                || "tracefs".equals(mount.fsType) || "overlay".equals(mount.fsType)
                && path.startsWith("/apex/")) {
            return false;
        }
        return path.startsWith("/storage") || path.startsWith("/mnt/media_rw")
                || path.equals("/data") || path.equals("/system") || path.equals("/vendor")
                || path.equals("/product") || path.equals("/");
    }
}
