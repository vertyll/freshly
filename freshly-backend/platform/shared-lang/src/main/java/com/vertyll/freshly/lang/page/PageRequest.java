package com.vertyll.freshly.lang.page;

/**
 * A request for a page of results, expressed without Spring Data.
 *
 * <p>
 * A use case takes this and returns a {@link PageResult}; the conversion to and
 * from {@code org.springframework.data.domain.ScrollPosition} happens in the web
 * adapter. Accepting Spring's {@code Pageable} inside the hexagon would put the
 * whole framework on the application layer's classpath in order to express a
 * place and a number.
 *
 * @param from where the page starts
 * @param limit how many entries to give at most
 * @param counted whether the reader asks how many entries the whole list has
 */
public record PageRequest(PageCursor from, int limit, boolean counted) {

    public static final int MAX_LIMIT = 100;

    private static final String LIMIT_NOT_POSITIVE = "Limit must be positive";
    private static final String LIMIT_TOO_LARGE = "Limit must not exceed " + MAX_LIMIT;

    public PageRequest {
        if (limit <= 0) {
            throw new IllegalArgumentException(LIMIT_NOT_POSITIVE);
        }
        if (limit > MAX_LIMIT) {
            throw new IllegalArgumentException(LIMIT_TOO_LARGE);
        }
    }

    /** A request for the start of a list and the number of all its entries. */
    public static PageRequest first(int limit) {
        return new PageRequest(PageCursor.FIRST, limit, true);
    }
}
