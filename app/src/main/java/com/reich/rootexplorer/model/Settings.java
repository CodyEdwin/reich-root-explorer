package com.reich.rootexplorer.model;

import android.content.Context;
import android.content.SharedPreferences;

/** Typed wrapper around SharedPreferences; one place for every key/default. */
public final class Settings {

    private static final String FILE = "reich_root_explorer";
    private static final String KEY_HIDDEN = "show_hidden";
    private static final String KEY_ROOT = "use_root";
    private static final String KEY_COMPACT = "compact";
    private static final String KEY_CONNECTORS = "tree_connectors";
    private static final String KEY_CONFIRM_DELETE = "confirm_delete";
    private static final String KEY_STORAGE_ASKED = "storage_asked";
    private static final String KEY_ACTIVE_PANE = "active_pane";
    private static final String KEY_PANE_PREFIX = "pane_";
    private static final String KEY_BOOKMARKS = "bookmarks";

    private final SharedPreferences prefs;

    public Settings(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public boolean showHidden() {
        return prefs.getBoolean(KEY_HIDDEN, false);
    }

    public void setShowHidden(boolean value) {
        prefs.edit().putBoolean(KEY_HIDDEN, value).apply();
    }

    public boolean useRoot() {
        return prefs.getBoolean(KEY_ROOT, true);
    }

    public void setUseRoot(boolean value) {
        prefs.edit().putBoolean(KEY_ROOT, value).apply();
    }

    public boolean compactRows() {
        return prefs.getBoolean(KEY_COMPACT, false);
    }

    public void setCompactRows(boolean value) {
        prefs.edit().putBoolean(KEY_COMPACT, value).apply();
    }

    public boolean treeConnectors() {
        return prefs.getBoolean(KEY_CONNECTORS, true);
    }

    public void setTreeConnectors(boolean value) {
        prefs.edit().putBoolean(KEY_CONNECTORS, value).apply();
    }

    public boolean confirmDelete() {
        return prefs.getBoolean(KEY_CONFIRM_DELETE, true);
    }

    public void setConfirmDelete(boolean value) {
        prefs.edit().putBoolean(KEY_CONFIRM_DELETE, value).apply();
    }

    public boolean storageAsked() {
        return prefs.getBoolean(KEY_STORAGE_ASKED, false);
    }

    public void setStorageAsked(boolean value) {
        prefs.edit().putBoolean(KEY_STORAGE_ASKED, value).apply();
    }

    public int activePane() {
        return prefs.getInt(KEY_ACTIVE_PANE, 0);
    }

    public void setActivePane(int pane) {
        prefs.edit().putInt(KEY_ACTIVE_PANE, pane).apply();
    }

    public PaneState pane(int index) {
        return PaneState.fromJson(prefs.getString(KEY_PANE_PREFIX + index, null),
                index == 0 ? "/storage/emulated/0" : "/",
                PaneState.Mode.TREE);
    }

    public void savePane(int index, PaneState state) {
        prefs.edit().putString(KEY_PANE_PREFIX + index, state.toJson().toString()).apply();
    }

    public String bookmarksJson() {
        return prefs.getString(KEY_BOOKMARKS, "[]");
    }

    public void saveBookmarks(String json) {
        prefs.edit().putString(KEY_BOOKMARKS, json).apply();
    }

    public void resetPanes() {
        prefs.edit()
                .remove(KEY_PANE_PREFIX + 0)
                .remove(KEY_PANE_PREFIX + 1)
                .putInt(KEY_ACTIVE_PANE, 0)
                .apply();
    }
}
