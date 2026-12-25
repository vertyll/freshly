package com.vertyll.freshly.lang.page;

import java.util.Collection;
import java.util.List;

/**
 * A whole list as an answer, for one that stays short.
 *
 * <p>
 * The entries are under the same name as in {@link PagedResponse}, and in an object, so that
 * paging can be added without breaking a client.
 */
public record ListResponse<T>(List<T> items) {

    public ListResponse {
        items = List.copyOf(items);
    }

    public static <T> ListResponse<T> of(Collection<T> items) {
        return new ListResponse<>(List.copyOf(items));
    }
}
