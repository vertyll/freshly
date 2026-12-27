package com.vertyll.freshly.lang.page;

import java.util.Map;

/**
 * Where a page of a list starts: next to the entry with these values of the fields the list is sorted by.
 *
 * <p>
 * Unlike a number of entries to skip it does not move when another is added or deleted, so nothing repeats
 * and nothing is left out. A client gets it encrypted, inside a link that it follows as it is.
 *
 * @param backward whether the page is the one before that entry rather than after it
 * @param keys the values by the name of their field; none for an end of the list
 */
public record PageCursor(boolean backward, Map<String, Object> keys) {
    public static final PageCursor FIRST = new PageCursor(false, Map.of());
    public static final PageCursor LAST = new PageCursor(true, Map.of());

    public PageCursor {
        keys = Map.copyOf(keys);
    }

    public static PageCursor after(Map<String, Object> keys) {
        return new PageCursor(false, keys);
    }

    public static PageCursor before(Map<String, Object> keys) {
        return new PageCursor(true, keys);
    }
}
