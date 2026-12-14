package com.reich.rootexplorer.model;

import com.reich.rootexplorer.fs.FileEntry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Global, in-memory clipboard shared by both panes. This deliberately mirrors
 * the X-plore workflow: select in pane 1, swipe, paste into pane 2.
 *
 * It is not persisted: copying a path list across a reboot could surprise the
 * user with stale destinations.
 */
public final class ClipboardStore {

    public enum Mode {
        COPY, MOVE
    }

    private static final ClipboardStore INSTANCE = new ClipboardStore();

    private final List<FileEntry> items = new ArrayList<>();
    private Mode mode = Mode.COPY;
    private String sourcePath = "/";
    private int sourcePane = 0;

    private ClipboardStore() {
    }

    public static ClipboardStore get() {
        return INSTANCE;
    }

    public synchronized void set(List<FileEntry> entries, Mode newMode,
                                 String source, int pane) {
        items.clear();
        items.addAll(entries);
        mode = newMode;
        sourcePath = source == null ? "/" : source;
        sourcePane = pane;
    }

    public synchronized List<FileEntry> items() {
        return Collections.unmodifiableList(new ArrayList<>(items));
    }

    public synchronized boolean isEmpty() {
        return items.isEmpty();
    }

    public synchronized int count() {
        return items.size();
    }

    public synchronized Mode mode() {
        return mode;
    }

    public synchronized void setMode(Mode newMode) {
        mode = newMode;
    }

    public synchronized String sourcePath() {
        return sourcePath;
    }

    public synchronized int sourcePane() {
        return sourcePane;
    }

    public synchronized void clear() {
        items.clear();
        mode = Mode.COPY;
    }
}
