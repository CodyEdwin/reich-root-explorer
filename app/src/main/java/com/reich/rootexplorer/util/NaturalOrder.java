package com.reich.rootexplorer.util;

import java.util.Comparator;

/**
 * "file2" sorts before "file10" instead of after it. Case-insensitive primary
 * comparison keeps "Download" and "download" adjacent; the case-sensitive
 * fallback makes the order deterministic.
 */
public final class NaturalOrder implements Comparator<String> {

    public static final NaturalOrder INSTANCE = new NaturalOrder();

    private NaturalOrder() {
    }

    @Override
    public int compare(String a, String b) {
        if (a == null && b == null) {
            return 0;
        }
        if (a == null) {
            return -1;
        }
        if (b == null) {
            return 1;
        }
        int i = 0;
        int j = 0;
        while (i < a.length() && j < b.length()) {
            char ca = a.charAt(i);
            char cb = b.charAt(j);
            if (Character.isDigit(ca) && Character.isDigit(cb)) {
                int startA = i;
                int startB = j;
                while (i < a.length() && Character.isDigit(a.charAt(i))) {
                    i++;
                }
                while (j < b.length() && Character.isDigit(b.charAt(j))) {
                    j++;
                }
                String na = a.substring(startA, i);
                String nb = b.substring(startB, j);
                // Strip leading zeros so 001 and 1 compare equal numerically.
                String ta = na.replaceFirst("^0+(?!$)", "");
                String tb = nb.replaceFirst("^0+(?!$)", "");
                if (ta.length() != tb.length()) {
                    return ta.length() < tb.length() ? -1 : 1;
                }
                int cmp = ta.compareTo(tb);
                if (cmp != 0) {
                    return cmp;
                }
                continue;
            }
            char la = Character.toLowerCase(ca);
            char lb = Character.toLowerCase(cb);
            if (la != lb) {
                return la < lb ? -1 : 1;
            }
            i++;
            j++;
        }
        if (i < a.length()) {
            return 1;
        }
        if (j < b.length()) {
            return -1;
        }
        return a.compareTo(b);
    }
}
