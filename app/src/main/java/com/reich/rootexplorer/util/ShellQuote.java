package com.reich.rootexplorer.util;

import java.util.Collection;

/**
 * Single-quote shell escaping. Every user-controlled path, filename or search
 * term goes through this before it is concatenated into a su command.
 *
 * The technique is the POSIX one: close the quote, emit an escaped quote, then
 * reopen it: {@code it's} → {@code 'it'\''s'}.
 */
public final class ShellQuote {

    private ShellQuote() {
    }

    public static String quote(String value) {
        if (value == null) {
            return "''";
        }
        return "'" + value.replace("'", "'\\''") + "'";
    }

    public static String join(Collection<String> values) {
        StringBuilder sb = new StringBuilder();
        for (String value : values) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(quote(value));
        }
        return sb.toString();
    }

    /**
     * Escape glob metacharacters so a literal search query can be wrapped in
     * {@code *...*} and passed to find -iname. The stars added by the caller
     * are intentionally not escaped.
     */
    public static String escapeGlob(String query) {
        if (query == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(query.length() + 8);
        for (int i = 0; i < query.length(); i++) {
            char c = query.charAt(i);
            if (c == '\\' || c == '*' || c == '?' || c == '[' || c == ']') {
                sb.append('\\');
            }
            sb.append(c);
        }
        return sb.toString();
    }
}
