package org.makemytvmine.preview;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** A tiny offline test suite. No Android libraries, network or hardware needed. */
public final class FavoritesTest {
    private static void check(boolean ok, String problem) {
        if (!ok) throw new AssertionError(problem);
    }

    public static void main(String[] args) {
        for (int count = 0; count <= 15; count++) {
            Set<String> apps = new LinkedHashSet<>();
            for (int i = 0; i < count; i++) apps.add("example" + i);
            List<String> saved = Arrays.asList("gone", "example1", "example1", "", "example0");
            List<String> slots = Favorites.restore(apps, saved);
            check(slots.size() == 5, "Home must have five slots");
            check(Favorites.restore(apps, slots).equals(slots), "Order changed on reopen");
            if (count > 1) check(slots.get(1).equals("example1"), "Lost selected slot");
            if (count > 0) check(slots.get(4).equals("example0"), "Last slot moved");

            List<String> nonEmpty = new ArrayList<>(slots);
            nonEmpty.removeAll(Collections.singleton(""));
            check(new HashSet<>(nonEmpty).size() == nonEmpty.size(), "Duplicated an app");
            check(apps.containsAll(nonEmpty), "Found a missing app");
            check(nonEmpty.size() == Math.min(count, 5), "Unexpected number of apps");
        }
        List<String> slots = Arrays.asList("A", "B", "C", "D", "E");
        Favorites.choose(slots, 4, "B");
        check(slots.equals(Arrays.asList("A", "E", "C", "D", "B")), "Swap failed");
        Favorites.choose(slots, 0, "F");
        check(slots.equals(Arrays.asList("F", "E", "C", "D", "B")), "Replace failed");

        for (int row = 1; row <= 5; row++) {
            for (int other = 1; other <= 5; other++) {
                int previous = -1;
                for (int column = 0; column < row; column++) {
                    int next = Favorites.column(column, row, other);
                    check(next >= 0 && next < other, "Focus left the row");
                    check(next >= previous, "Reversed column order");
                    if (row == other) check(column == next, "Focus moved diagonally");
                    previous = next;
                }
            }
        }
        System.out.println("Favorite slots and D-pad row mapping passed.");
    }
}
