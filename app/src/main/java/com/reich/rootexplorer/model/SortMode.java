package com.reich.rootexplorer.model;

import com.reich.rootexplorer.fs.FileEntry;
import com.reich.rootexplorer.fs.FileKind;
import com.reich.rootexplorer.util.NaturalOrder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Sort field + direction + "folders first", shared by both panes. */
public enum SortMode {
    NAME("Name"),
    SIZE("Size"),
    MODIFIED("Date modified"),
    TYPE("Type");

    public final String label;

    SortMode(String label) {
        this.label = label;
    }

    /**
     * Stable sorting with folders first. Directories deliberately use the same
     * comparator as files for NAME/MODIFIED/TYPE; SIZE places directories after
     * same-size files only as a deterministic tie-breaker.
     */
    public static Comparator<FileEntry> comparator(SortMode mode, boolean ascending,
                                                   boolean foldersFirst) {
        Comparator<FileEntry> byName = (a, b) -> NaturalOrder.INSTANCE.compare(a.name, b.name);
        Comparator<FileEntry> primary;
        switch (mode) {
            case SIZE:
                primary = (a, b) -> {
                    long sa = a.directory ? -1L : a.size;
                    long sb = b.directory ? -1L : b.size;
                    return Long.compare(sa, sb);
                };
                break;
            case MODIFIED:
                primary = (a, b) -> Long.compare(a.lastModified, b.lastModified);
                break;
            case TYPE:
                primary = (a, b) -> {
                    FileKind ka = a.kind();
                    FileKind kb = b.kind();
                    int c = Integer.compare(ka.ordinal(), kb.ordinal());
                    return c != 0 ? c : byName.compare(a, b);
                };
                break;
            case NAME:
            default:
                primary = byName;
                break;
        }
        Comparator<FileEntry> comparator = primary;
        if (!ascending) {
            comparator = comparator.reversed();
        }
        // Folders first is applied *after* direction so descending never puts
        // folders below files.
        if (foldersFirst) {
            Comparator<FileEntry> folders = (a, b) -> {
                if (a.directory == b.directory) {
                    return 0;
                }
                return a.directory ? -1 : 1;
            };
            comparator = folders.thenComparing(comparator);
        }
        return comparator;
    }

    public static List<FileEntry> sort(List<FileEntry> input, SortMode mode,
                                       boolean ascending, boolean foldersFirst) {
        List<FileEntry> copy = new ArrayList<>(input);
        copy.sort(comparator(mode, ascending, foldersFirst));
        return copy;
    }
}
