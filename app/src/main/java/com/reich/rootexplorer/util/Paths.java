package com.reich.rootexplorer.util;

/**
 * POSIX-ish path helpers. The file manager deliberately works with absolute
 * strings instead of {@link java.io.File}: paths like "/data/user/0" cannot be
 * represented reliably by File on Android, and remote/su listings are strings.
 *
 * Normalisation is lexical only (it does not resolve symlinks), which keeps
 * history and tree nodes stable even when a link target changes.
 */
public final class Paths {

    private Paths() {
    }

    /** Collapse duplicate slashes and resolve "." / ".." without touching disk. */
    public static String normalize(String path) {
        if (path == null || path.isEmpty()) {
            return "/";
        }
        String p = path.trim();
        if (p.isEmpty()) {
            return "/";
        }
        boolean absolute = p.startsWith("/");
        String[] parts = p.split("/");
        java.util.ArrayDeque<String> out = new java.util.ArrayDeque<>();
        for (String part : parts) {
            if (part.isEmpty() || ".".equals(part)) {
                continue;
            }
            if ("..".equals(part)) {
                if (!out.isEmpty()) {
                    out.removeLast();
                }
            } else {
                out.addLast(part);
            }
        }
        StringBuilder sb = new StringBuilder();
        if (absolute) {
            sb.append('/');
        }
        boolean first = true;
        for (String part : out) {
            if (!first) {
                sb.append('/');
            }
            sb.append(part);
            first = false;
        }
        if (sb.length() == 0) {
            return "/";
        }
        if (sb.length() > 1 && sb.charAt(sb.length() - 1) == '/') {
            sb.setLength(sb.length() - 1);
        }
        return sb.toString();
    }

    /** Last path component; "/" returns "/". */
    public static String name(String path) {
        String p = normalize(path);
        if ("/".equals(p)) {
            return "/";
        }
        int slash = p.lastIndexOf('/');
        return slash < 0 ? p : p.substring(slash + 1);
    }

    /** Parent directory; "/" returns "/". */
    public static String parent(String path) {
        String p = normalize(path);
        if ("/".equals(p)) {
            return "/";
        }
        int slash = p.lastIndexOf('/');
        return slash <= 0 ? "/" : p.substring(0, slash);
    }

    /** Join a directory and a single child name. */
    public static String join(String dir, String name) {
        String d = normalize(dir);
        if ("/".equals(d)) {
            return "/" + name;
        }
        return d + "/" + name;
    }

    /** True when {@code parent} is the same as or above {@code child}. */
    public static boolean isAncestor(String parent, String child) {
        String p = normalize(parent);
        String c = normalize(child);
        return c.equals(p) || c.startsWith("/".equals(p) ? "/" : p + "/");
    }

    /** Labels used by the breadcrumb bar for well-known system folders. */
    public static String prettySegment(String path, String segment) {
        if ("0".equals(segment) && path.endsWith("/storage/emulated/0")) {
            return "Internal";
        }
        if ("0".equals(segment) && path.contains("/storage/emulated/0/")) {
            return "Internal";
        }
        if ("data".equals(segment) && "/data".equals(path)) {
            return "App data";
        }
        if ("system".equals(segment) && "/system".equals(path)) {
            return "System";
        }
        return segment;
    }

    /**
     * Reject names that would escape the intended directory or break shell
     * quoting assumptions. Spaces and unicode are allowed.
     */
    public static boolean isValidName(String name) {
        return name != null
                && !name.isEmpty()
                && !".".equals(name)
                && !"..".equals(name)
                && name.indexOf('/') < 0
                && name.indexOf('\0') < 0;
    }

    /** "12.4 MB" style is handled by Humanize; this is for status paths. */
    public static String ellipsizeMiddle(String text, int max) {
        if (text == null || text.length() <= max) {
            return text;
        }
        int keep = Math.max(3, (max - 1) / 2);
        return text.substring(0, keep) + "…" + text.substring(text.length() - keep);
    }
}
