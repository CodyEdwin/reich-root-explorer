package com.reich.rootexplorer.fs;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.HashMap;
import java.util.Map;

/**
 * Maps Android uid/gid numbers to names for Java-side listings.
 *
 * /system/etc/passwd exists on every production Android build and is world
 * readable. A few very common service ids are hard-coded as a fallback for
 * stripped-down images.
 */
final class UnixUsers {

    private static final Map<Integer, String> USERS = new HashMap<>();
    private static final Map<Integer, String> GROUPS = new HashMap<>();
    private static volatile boolean loaded;

    private UnixUsers() {
    }

    static synchronized String user(int uid) {
        ensureLoaded();
        String name = USERS.get(uid);
        return name != null ? name : Integer.toString(uid);
    }

    static synchronized String group(int gid) {
        ensureLoaded();
        String name = GROUPS.get(gid);
        return name != null ? name : Integer.toString(gid);
    }

    private static void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        seed();
        read(new File("/system/etc/passwd"), false);
        read(new File("/vendor/etc/passwd"), false);
        read(new File("/etc/passwd"), false);
        read(new File("/system/etc/group"), true);
        read(new File("/vendor/etc/group"), true);
        read(new File("/etc/group"), true);
    }

    private static void seed() {
        USERS.put(0, "root");
        USERS.put(1000, "system");
        USERS.put(1001, "radio");
        USERS.put(1002, "bluetooth");
        USERS.put(1004, "input");
        USERS.put(1005, "audio");
        USERS.put(1006, "camera");
        USERS.put(1007, "log");
        USERS.put(1008, "compass");
        USERS.put(1009, "mount");
        USERS.put(1010, "wifi");
        USERS.put(1011, "adb");
        USERS.put(1012, "install");
        USERS.put(1013, "media");
        USERS.put(1014, "dhcp");
        USERS.put(1015, "sdcard_rw");
        USERS.put(1016, "vpn");
        USERS.put(1017, "keystore");
        USERS.put(1018, "usb");
        USERS.put(1019, "drm");
        USERS.put(1020, "mdnsr");
        USERS.put(1021, "gps");
        USERS.put(1023, "media_rw");
        USERS.put(1032, "sdcard_r");
        USERS.put(1078, "ext_data_rw");
        USERS.put(1079, "ext_obb_rw");
        USERS.put(2000, "shell");

        GROUPS.put(0, "root");
        GROUPS.put(1000, "system");
        GROUPS.put(1004, "input");
        GROUPS.put(1015, "sdcard_rw");
        GROUPS.put(1023, "media_rw");
        GROUPS.put(2000, "shell");
        GROUPS.put(3001, "net_bt_admin");
        GROUPS.put(3002, "net_bt");
        GROUPS.put(3003, "inet");
        GROUPS.put(3006, "net_bw_stats");
        GROUPS.put(3009, "readproc");
    }

    private static void read(File file, boolean groupFile) {
        if (!file.canRead()) {
            return;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split(":");
                if (parts.length < 3) {
                    continue;
                }
                String name = parts[0];
                int id;
                try {
                    id = Integer.parseInt(parts[2]);
                } catch (NumberFormatException e) {
                    continue;
                }
                if (groupFile) {
                    GROUPS.putIfAbsent(id, name);
                } else {
                    USERS.putIfAbsent(id, name);
                }
            }
        } catch (Exception ignored) {
        }
    }
}
