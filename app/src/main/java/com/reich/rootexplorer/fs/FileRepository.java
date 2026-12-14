package com.reich.rootexplorer.fs;

import android.content.Context;
import android.os.StatFs;

import com.reich.rootexplorer.util.ShellQuote;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Chooses between root and unprivileged access, adds a short listing cache and
 * exposes the few byte-level helpers the viewers need.
 *
 * The rest of the app never talks to RootShell/JavaFileSystem directly; that
 * keeps root-vs-shell behaviour consistent and makes it easy to add another
 * backend later (SAF, MTP, ...).
 */
public final class FileRepository {

    public static final class Listing {
        public final List<FileEntry> entries;
        public final String error;
        public final boolean rootRequired;
        public final boolean viaRoot;

        Listing(List<FileEntry> entries, String error, boolean rootRequired, boolean viaRoot) {
            this.entries = entries == null ? new ArrayList<>() : entries;
            this.error = error;
            this.rootRequired = rootRequired;
            this.viaRoot = viaRoot;
        }
    }

    private final Context context;
    private final RootShell shell;
    private final JavaFileSystem javaFs = new JavaFileSystem();
    private final RootFileSystem rootFs;
    private final ListingCache cache = new ListingCache();

    public FileRepository(Context context) {
        this.context = context.getApplicationContext();
        this.shell = RootShell.get();
        this.rootFs = new RootFileSystem(shell);
    }

    public boolean rootAvailable() {
        return shell.isRoot();
    }

    public RootShell shell() {
        return shell;
    }

    /**
     * @param useRoot whether the user allows root; the listing still falls back
     *                to Java when root is unavailable.
     */
    public Listing list(String path, boolean useRoot, boolean force) {
        boolean root = useRoot && shell.isRoot();
        if (!force) {
            List<FileEntry> cached = cache.get(path + (root ? "|r" : "|j"));
            if (cached != null) {
                return new Listing(cached, null, false, root);
            }
        }
        if (root) {
            try {
                List<FileEntry> entries = rootFs.list(path);
                cache.put(path + "|r", entries);
                return new Listing(entries, null, false, true);
            } catch (IOException e) {
                // Root failed: for shared storage it may be a transient shell
                // problem, so try Java before surfacing an error.
                try {
                    List<FileEntry> entries = javaFs.list(path);
                    cache.put(path + "|j", entries);
                    return new Listing(entries, e.getMessage(), false, false);
                } catch (IOException javaError) {
                    return new Listing(new ArrayList<>(),
                            message(javaError), needsRoot(javaError), true);
                }
            }
        }
        try {
            List<FileEntry> entries = javaFs.list(path);
            cache.put(path + "|j", entries);
            return new Listing(entries, null, false, false);
        } catch (IOException e) {
            // Java refused. If su is already available, try it anyway. Never
            // trigger a permission prompt from a background listing.
            if (useRoot && shell.isRoot()) {
                try {
                    List<FileEntry> entries = rootFs.list(path);
                    cache.put(path + "|r", entries);
                    return new Listing(entries, null, false, true);
                } catch (IOException rootError) {
                    return new Listing(new ArrayList<>(), message(rootError), needsRoot(e), true);
                }
            }
            return new Listing(new ArrayList<>(), message(e), needsRoot(e), false);
        }
    }

    public FileEntry stat(String path, boolean useRoot) throws IOException {
        if (useRoot && shell.isRoot()) {
            return rootFs.stat(path);
        }
        return javaFs.stat(path);
    }

    public boolean exists(String path, boolean useRoot) {
        if (useRoot && shell.isRoot()) {
            return rootFs.exists(path);
        }
        return javaFs.exists(path);
    }

    public boolean isDirectory(String path, boolean useRoot) {
        try {
            return stat(path, useRoot).directory;
        } catch (IOException e) {
            return new File(path).isDirectory();
        }
    }

    public byte[] readBytes(String path, int maxBytes, boolean useRoot) throws IOException {
        if (useRoot && shell.isRoot()) {
            return RootCommand.readBytes(path, maxBytes);
        }
        File file = new File(path);
        if (!file.canRead()) {
            throw new FileSystem.PermissionException("Permission denied");
        }
        long length = file.length();
        if (length > maxBytes) {
            throw new IOException("File exceeds size limit");
        }
        try (InputStream in = new FileInputStream(file)) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(
                    (int) Math.min(length, 64 * 1024));
            byte[] buffer = new byte[64 * 1024];
            int read;
            int total = 0;
            while ((read = in.read(buffer)) >= 0) {
                total += read;
                if (total > maxBytes) {
                    throw new IOException("File exceeds size limit");
                }
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        }
    }

    public String readText(String path, int maxBytes, boolean useRoot) throws IOException {
        return new String(readBytes(path, maxBytes, useRoot), java.nio.charset.StandardCharsets.UTF_8);
    }

    public void writeBytes(String path, byte[] data, boolean useRoot) throws IOException {
        if (useRoot && shell.isRoot()) {
            RootCommand.writeBytes(path, data);
            return;
        }
        File file = new File(path);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Cannot create parent folder");
        }
        try (OutputStream out = new FileOutputStream(file)) {
            out.write(data);
        }
    }

    /** du -sk for directories; direct length for files. */
    public long calculateSize(String path, boolean useRoot) throws IOException {
        FileEntry entry;
        try {
            entry = stat(path, useRoot);
        } catch (IOException e) {
            entry = new FileEntry(path, new File(path).isDirectory(), false, null,
                    -1L, 0L, -1, null, null, null, null);
        }
        if (!entry.directory) {
            return Math.max(0L, entry.size);
        }
        if (useRoot && shell.isRoot()) {
            RootShell.Result result = shell.execute(
                    "LC_ALL=C du -sk -- " + ShellQuote.quote(path), 120_000L);
            if (result.ok()) {
                String first = result.output.trim().split("\\s+")[0];
                try {
                    return Long.parseLong(first) * 1024L;
                } catch (NumberFormatException ignored) {
                }
            }
            throw new IOException(result.output.trim().isEmpty()
                    ? "Cannot calculate size" : result.output.trim());
        }
        return javaDirectorySize(new File(path), 0);
    }

    private long javaDirectorySize(File file, int depth) {
        if (depth > 64) {
            return 0;
        }
        if (!file.isDirectory()) {
            return Math.max(0L, file.length());
        }
        String[] names = file.list();
        if (names == null) {
            return 0;
        }
        long total = 0;
        for (String name : names) {
            total += javaDirectorySize(new File(file, name), depth + 1);
        }
        return total;
    }

    /** Free bytes for the file system behind path; -1 when unknown. */
    public long freeSpace(String path) {
        try {
            StatFs stat = new StatFs(path);
            return stat.getAvailableBytes();
        } catch (Throwable e) {
            String probe = path;
            while (probe != null && !new File(probe).exists()) {
                probe = new File(probe).getParent();
            }
            if (probe != null) {
                try {
                    return new StatFs(probe).getAvailableBytes();
                } catch (Throwable ignored) {
                }
            }
            return -1L;
        }
    }

    public long totalSpace(String path) {
        try {
            return new StatFs(path).getTotalBytes();
        } catch (Throwable e) {
            return -1L;
        }
    }

    public void invalidate(String path) {
        cache.invalidate(path);
    }

    public void invalidateAll() {
        cache.clear();
    }

    private static String message(IOException e) {
        String m = e.getMessage();
        if (m == null || m.trim().isEmpty()) {
            return "Cannot open folder";
        }
        // The raw ls error is useful but too long for a phone empty state.
        int newline = m.indexOf('\n');
        return newline > 0 ? m.substring(0, newline) : m;
    }

    private static boolean needsRoot(IOException e) {
        String m = e.getMessage();
        return m != null && (m.contains("Permission denied") || m.contains("EACCES")
                || m.contains("not permitted"));
    }
}
