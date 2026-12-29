package com.fireframe.home;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

// Comma separated lists of package names, as they're saved in the preferences: "a,b,c". "" is the empty list.
final class CsvList {
    private CsvList() {}

    static boolean has(String csv, String item) {
        return !item.isEmpty() && Arrays.asList(csv.split(",")).contains(item);
    }

    static String add(String csv, String item) {
        if (item.isEmpty() || has(csv, item)) return csv;
        return csv.isEmpty() ? item : csv + "," + item;
    }

    // Also drops empty items, so a list that got a stray comma comes out clean.
    static String remove(String csv, String item) {
        StringBuilder out = new StringBuilder();
        for (String s : csv.split(",")) {
            if (s.isEmpty() || s.equals(item)) continue;
            if (out.length() > 0) out.append(',');
            out.append(s);
        }
        return out.toString();
    }

    // The shown items in their order, with the saved ones in keep, which aren't shown right now, back behind the
    // item they followed. Saved items that are neither shown nor in keep are gone.
    static List<String> merge(List<String> shown, List<String> saved, Collection<String> keep) {
        List<String> out = new ArrayList<>(shown);
        String before = null;
        for (String item : saved) {
            if (item.isEmpty()) continue; // "" split is one empty item
            if (!out.contains(item)) {
                if (!keep.contains(item)) continue;
                out.add(before == null ? 0 : out.indexOf(before) + 1, item);
            }
            before = item;
        }
        return out;
    }
}
