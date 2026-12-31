package org.makemytvmine.preview;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/** Stable slots for installed apps. An empty string represents a free slot. */
final class Favorites {
    static final int COUNT = 5;

    static List<String> restore(Set<String> installed, List<String> saved) {
        List<String> slots = new ArrayList<>(Collections.nCopies(COUNT, ""));
        for (int i = 0; i < Math.min(COUNT, saved.size()); i++) {
            String key = saved.get(i);
            if (installed.contains(key) && !slots.contains(key)) slots.set(i, key);
        }
        for (String key : installed) {
            int i = slots.indexOf("");
            if (i < 0) break;
            if (!slots.contains(key)) slots.set(i, key);
        }
        return slots;
    }

    static void choose(List<String> slots, int index, String key) {
        int previous = slots.indexOf(key);
        if (previous >= 0) Collections.swap(slots, previous, index);
        else slots.set(index, key);
    }

    // Map a column onto the nearest tile in a row of a different length.
    static int column(int index, int sourceCount, int targetCount) {
        return Math.min(targetCount - 1, (2 * index + 1) * targetCount / (2 * sourceCount));
    }
}
