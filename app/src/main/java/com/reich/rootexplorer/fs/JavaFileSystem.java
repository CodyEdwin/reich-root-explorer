package com.reich.rootexplorer.fs;

import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Unprivileged listing via android.system.Os. Os.lstat gives us real modes,
 * owners and symlink targets without shelling out, which makes shared storage
 * fast even on a non-rooted device.
 *
 * Android 11+ still needs MANAGE_EXTERNAL_STORAGE for shared storage; the app
 * requests that separately. Root-only directories simply fail with EACCES and
 * the repository falls back to su.
 */
public final class JavaFileSystem implements FileSystem {

    @Override
    public List<FileEntry> list(String path) throws IOException {
        File dir = new File(path);
        String[] names = dir.list();
        if (names == null) {
            if (!dir.exists()) {
                throw new IOException("No such file or directory");
            }
            throw new PermissionException("Permission denied");
        }
        List<FileEntry> entries = new ArrayList<>(names.length);
        for (String name : names) {
            String child = "/".equals(path) ? "/" + name : path + "/" + name;
            try {
                entries.add(entry(child));
            } catch (Exception e) {
                // One unreadable entry should not hide the whole folder.
                entries.add(new FileEntry(child, new File(child).isDirectory(), false,
                        null, -1L, 0L, -1, null, null, null, null,
                        "Permission denied"));
            }
        }
        return entries;
    }

    @Override
    public FileEntry stat(String path) throws IOException {
        return entry(path);
    }

    @Override
    public boolean exists(String path) {
        try {
            Os.lstat(path);
            return true;
        } catch (Exception e) {
            return new File(path).exists();
        }
    }

    private FileEntry entry(String path) throws IOException {
        StructStat st;
        try {
            st = Os.lstat(path);
        } catch (Exception e) {
            throw new IOException(e.getMessage() == null ? "Cannot stat" : e.getMessage());
        }
        boolean symlink = OsConstants.S_ISLNK(st.st_mode);
        boolean directory = OsConstants.S_ISDIR(st.st_mode);
        String target = null;
        if (symlink) {
            try {
                target = Os.readlink(path);
            } catch (Exception ignored) {
            }
            // A link to a directory should behave like a directory in tree mode.
            try {
                StructStat followed = Os.stat(path);
                if (OsConstants.S_ISDIR(followed.st_mode)) {
                    directory = true;
                }
            } catch (Exception ignored) {
            }
        }
        int mode = st.st_mode & 07777;
        String selinux = null;
        try {
            byte[] value = Os.getxattr(path, "security.selinux");
            if (value != null) {
                selinux = new String(value, StandardCharsets.UTF_8).replace("\u0000", "").trim();
            }
        } catch (Exception ignored) {
        }
        boolean isDir = directory;
        long size = isDir ? -1L : st.st_size;
        String type = typeLabel(st.st_mode);
        return new FileEntry(
                path,
                isDir,
                symlink,
                target,
                size,
                st.st_mtime * 1000L,
                mode,
                UnixUsers.user(st.st_uid),
                UnixUsers.group(st.st_gid),
                selinux,
                type
        );
    }

    private static String typeLabel(int mode) {
        if (OsConstants.S_ISDIR(mode)) return "directory";
        if (OsConstants.S_ISLNK(mode)) return "symbolic link";
        if (OsConstants.S_ISCHR(mode)) return "character device";
        if (OsConstants.S_ISBLK(mode)) return "block device";
        if (OsConstants.S_ISFIFO(mode)) return "FIFO";
        if (OsConstants.S_ISSOCK(mode)) return "socket";
        return "regular file";
    }
}
