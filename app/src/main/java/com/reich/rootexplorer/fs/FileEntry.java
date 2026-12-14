package com.reich.rootexplorer.fs;

import com.reich.rootexplorer.util.MimeTypes;
import com.reich.rootexplorer.util.Paths;

import java.util.Objects;

/**
 * Immutable description of one file-system entry.
 *
 * Entries come from two very different sources (android.system.Os and a
 * toybox `ls -la` listing), so unknown metadata is represented explicitly:
 * {@code size < 0} means "not measured", {@code mode < 0} means "not known",
 * and null strings mean "not available". This avoids pretending a directory is
 * 4 KiB just because the raw listing showed its inode entry size.
 */
public final class FileEntry {

    public final String path;
    public final String name;
    public final boolean directory;
    public final boolean symlink;
    public final String linkTarget;
    public final long size;
    public final long lastModified;
    public final int mode;
    public final String owner;
    public final String group;
    public final String selinux;
    /** "directory", "regular file", "character device", ... when known. */
    public final String typeLabel;
    public final String error;

    public FileEntry(String path,
                     boolean directory,
                     boolean symlink,
                     String linkTarget,
                     long size,
                     long lastModified,
                     int mode,
                     String owner,
                     String group,
                     String selinux,
                     String typeLabel) {
        this(path, directory, symlink, linkTarget, size, lastModified, mode,
                owner, group, selinux, typeLabel, null);
    }

    public FileEntry(String path,
                     boolean directory,
                     boolean symlink,
                     String linkTarget,
                     long size,
                     long lastModified,
                     int mode,
                     String owner,
                     String group,
                     String selinux,
                     String typeLabel,
                     String error) {
        this.path = Paths.normalize(path);
        this.name = Paths.name(this.path);
        this.directory = directory;
        this.symlink = symlink;
        this.linkTarget = linkTarget;
        this.size = size;
        this.lastModified = lastModified;
        this.mode = mode;
        this.owner = owner;
        this.group = group;
        this.selinux = selinux;
        this.typeLabel = typeLabel;
        this.error = error;
    }

    public static FileEntry directory(String path) {
        return new FileEntry(path, true, false, null, -1L, 0L, -1,
                null, null, null, "directory");
    }

    public static FileEntry file(String path, long size, long modified) {
        return new FileEntry(path, false, false, null, size, modified, -1,
                null, null, null, "regular file");
    }

    public boolean isHidden() {
        return name.startsWith(".") && name.length() > 1;
    }

    public String extension() {
        return MimeTypes.extension(name);
    }

    public FileKind kind() {
        return FileKind.of(this);
    }

    public boolean hasKnownSize() {
        return size >= 0;
    }

    /** A short value for the second line of a row. */
    public String metaLabel() {
        if (error != null) {
            return error;
        }
        if (symlink && linkTarget != null) {
            return "→ " + linkTarget;
        }
        return directory ? "Folder" : "File";
    }

    public FileEntry withError(String message) {
        return new FileEntry(path, directory, symlink, linkTarget, size,
                lastModified, mode, owner, group, selinux, typeLabel, message);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof FileEntry)) {
            return false;
        }
        return path.equals(((FileEntry) o).path);
    }

    @Override
    public int hashCode() {
        return Objects.hash(path);
    }

    @Override
    public String toString() {
        return path;
    }
}
