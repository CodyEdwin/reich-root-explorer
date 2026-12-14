package com.reich.rootexplorer.fs;

import com.reich.rootexplorer.util.ShellQuote;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Full file-system access through the persistent root shell.
 *
 * Listing is intentionally one `ls -la` call. When symlinks are present, a
 * second `find -L -type d` call identifies links that point at directories; this
 * is what lets the tree expand /sdcard, /dev/... and other system links without
 * a stat per row. That trade-off keeps /system (hundreds of links) responsive.
 */
public final class RootFileSystem implements FileSystem {

    private final RootShell shell;

    public RootFileSystem(RootShell shell) {
        this.shell = shell;
    }

    @Override
    public List<FileEntry> list(String path) throws IOException {
        RootShell.Result result = shell.execute("LC_ALL=C ls -la -- " + ShellQuote.quote(path));
        if (!result.ok()) {
            String error = firstErrorLine(result.output);
            throw new FileSystem.PermissionException(error == null ? "Cannot list folder" : error);
        }
        List<FileEntry> entries = LsParser.parse(result.output, path);
        if (entries.isEmpty() && looksLikeError(result.output)) {
            throw new FileSystem.PermissionException(firstErrorLine(result.output));
        }

        boolean hasLinks = false;
        for (FileEntry entry : entries) {
            if (entry.symlink) {
                hasLinks = true;
                break;
            }
        }
        if (hasLinks) {
            try {
                // -L follows links; print only directories. This is a single
                // extra shell call regardless of how many links are present.
                RootShell.Result dirs = shell.execute(
                        "find -L " + ShellQuote.quote(path)
                                + " -mindepth 1 -maxdepth 1 -type d -print 2>/dev/null");
                if (dirs.ok()) {
                    Set<String> directories = new HashSet<>();
                    for (String line : dirs.output.split("\n")) {
                        if (!line.isEmpty()) {
                            directories.add(line);
                        }
                    }
                    List<FileEntry> resolved = new ArrayList<>(entries.size());
                    for (FileEntry entry : entries) {
                        if (entry.symlink && directories.contains(entry.path) && !entry.directory) {
                            resolved.add(new FileEntry(entry.path, true, true, entry.linkTarget,
                                    -1L, entry.lastModified, entry.mode, entry.owner,
                                    entry.group, entry.selinux, "symbolic link"));
                        } else {
                            resolved.add(entry);
                        }
                    }
                    entries = resolved;
                }
            } catch (IOException ignored) {
                // Directory-link resolution is a nicety; keep the raw listing.
            }
        }
        return entries;
    }

    @Override
    public FileEntry stat(String path) throws IOException {
        String quoted = ShellQuote.quote(path);
        RootShell.Result result = shell.execute(
                "LC_ALL=C stat -c '%A|%s|%Y|%a|%U|%G|%C|%F|%n' -- " + quoted);
        FileEntry entry = StatParser.parse(result.output, path);
        if (entry == null) {
            // Older toybox builds lack one of the format specifiers. Fall back
            // to `ls -ld`, which at least gives type, mode, owner and size.
            RootShell.Result fallback = shell.execute("LC_ALL=C ls -ld -- " + quoted);
            if (!fallback.ok()) {
                throw new IOException(firstErrorLine(fallback.output));
            }
            entry = LsParser.parseLine(firstLine(fallback.output), path);
            if (entry == null) {
                throw new IOException("Cannot stat " + path);
            }
        }
        if (entry.symlink) {
            try {
                RootShell.Result target = shell.execute("readlink -- " + quoted);
                if (target.ok() && !target.output.trim().isEmpty()) {
                    entry = new FileEntry(entry.path, entry.directory, true,
                            target.output.trim(), entry.size, entry.lastModified,
                            entry.mode, entry.owner, entry.group, entry.selinux,
                            entry.typeLabel);
                }
            } catch (IOException ignored) {
            }
        }
        return entry;
    }

    @Override
    public boolean exists(String path) {
        try {
            RootShell.Result result = shell.execute("test -e " + ShellQuote.quote(path));
            return result.ok();
        } catch (IOException e) {
            return false;
        }
    }

    private static String firstLine(String value) {
        if (value == null) {
            return "";
        }
        int newline = value.indexOf('\n');
        return (newline < 0 ? value : value.substring(0, newline)).trim();
    }

    private static String firstErrorLine(String output) {
        if (output == null) {
            return null;
        }
        for (String line : output.split("\n")) {
            String t = line.trim();
            if (t.startsWith("ls:") || t.contains("Permission denied")
                    || t.contains("No such file") || t.contains("Not a directory")) {
                return t;
            }
        }
        return output.trim().isEmpty() ? null : firstLine(output);
    }

    private static boolean looksLikeError(String output) {
        return output != null && (output.contains("Permission denied")
                || output.contains("No such file") || output.contains("Not a directory"));
    }
}
