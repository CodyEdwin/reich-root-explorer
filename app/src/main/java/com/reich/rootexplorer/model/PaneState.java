package com.reich.rootexplorer.model;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Everything needed to recreate one pane after a rotation or process death.
 * History is deliberately not persisted (it would re-open stale paths after a
 * reboot); the current path, view mode and sort order are.
 */
public final class PaneState {

    public enum Mode {
        TREE, FILES
    }

    public String path;
    public Mode mode;
    public SortMode sort;
    public boolean ascending;
    public boolean foldersFirst;
    /** Expanded tree paths, persisted to restore a working tree. */
    public final Set<String> expanded = new LinkedHashSet<>();

    public PaneState(String path, Mode mode) {
        this.path = path;
        this.mode = mode;
        this.sort = SortMode.NAME;
        this.ascending = true;
        this.foldersFirst = true;
    }

    public JSONObject toJson() {
        JSONObject object = new JSONObject();
        try {
            object.put("path", path);
            object.put("mode", mode.name());
            object.put("sort", sort.name());
            object.put("ascending", ascending);
            object.put("folders", foldersFirst);
            JSONArray array = new JSONArray();
            int count = 0;
            for (String item : expanded) {
                if (count++ >= 200) {
                    break;
                }
                array.put(item);
            }
            object.put("expanded", array);
        } catch (JSONException ignored) {
        }
        return object;
    }

    public static PaneState fromJson(String json, String defaultPath, Mode defaultMode) {
        PaneState state = new PaneState(defaultPath, defaultMode);
        if (json == null || json.isEmpty()) {
            return state;
        }
        try {
            JSONObject object = new JSONObject(json);
            state.path = object.optString("path", defaultPath);
            String mode = object.optString("mode", defaultMode.name());
            state.mode = "FILES".equals(mode) ? Mode.FILES : Mode.TREE;
            String sort = object.optString("sort", SortMode.NAME.name());
            try {
                state.sort = SortMode.valueOf(sort);
            } catch (IllegalArgumentException ignored) {
            }
            state.ascending = object.optBoolean("ascending", true);
            state.foldersFirst = object.optBoolean("folders", true);
            JSONArray array = object.optJSONArray("expanded");
            if (array != null) {
                for (int i = 0; i < array.length(); i++) {
                    String item = array.optString(i, "");
                    if (!item.isEmpty()) {
                        state.expanded.add(item);
                    }
                }
            }
        } catch (JSONException ignored) {
        }
        return state;
    }
}
