package com.reich.rootexplorer.fs;

import java.io.IOException;
import java.util.List;

/**
 * The tiny surface the browser needs from a file system. Two implementations
 * exist: {@link JavaFileSystem} (works with the app's uid) and
 * {@link RootFileSystem} (works with uid 0 through su).
 */
public interface FileSystem {

    List<FileEntry> list(String path) throws IOException;

    FileEntry stat(String path) throws IOException;

    boolean exists(String path);

    /** Human-readable reason a list/stat failed, for the empty state. */
    final class PermissionException extends IOException {
        public PermissionException(String message) {
            super(message);
        }
    }
}
