package com.reich.rootexplorer.fs;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Very small TTL cache for directory listings.
 *
 * Both panes can show the same directory, and tree expansion often re-lists a
 * parent that was just fetched. A 2.5 s TTL removes that duplicate su traffic
 * without making Refresh feel stale (Refresh also bypasses the cache).
 */
final class ListingCache {

    private static final long TTL_MS = 2_500L;
    private static final int MAX_ENTRIES = 80;

    private static final class Item {
        final List<FileEntry> entries;
        final long stamp;

        Item(List<FileEntry> entries, long stamp) {
            this.entries = entries;
            this.stamp = stamp;
        }
    }

    private final Map<String, Item> cache = new HashMap<>();

    synchronized List<FileEntry> get(String path) {
        Item item = cache.get(path);
        if (item == null) {
            return null;
        }
        if (System.currentTimeMillis() - item.stamp > TTL_MS) {
            cache.remove(path);
            return null;
        }
        return new ArrayList<>(item.entries);
    }

    synchronized void put(String path, List<FileEntry> entries) {
        if (cache.size() >= MAX_ENTRIES) {
            long oldest = Long.MAX_VALUE;
            String oldestKey = null;
            Iterator<Map.Entry<String, Item>> it = cache.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<String, Item> entry = it.next();
                if (entry.getValue().stamp < oldest) {
                    oldest = entry.getValue().stamp;
                    oldestKey = entry.getKey();
                }
            }
            if (oldestKey != null) {
                cache.remove(oldestKey);
            }
        }
        cache.put(path, new Item(new ArrayList<>(entries), System.currentTimeMillis()));
    }

    synchronized void invalidate(String path) {
        // Keys carry a |r / |j backend suffix; child keys start with path + "/".
        String prefix = "/".equals(path) ? "/" : path + "/";
        cache.keySet().removeIf(key -> key.equals(path)
                || key.startsWith(path + "|")
                || key.startsWith(prefix));
    }

    synchronized void clear() {
        cache.clear();
    }
}
