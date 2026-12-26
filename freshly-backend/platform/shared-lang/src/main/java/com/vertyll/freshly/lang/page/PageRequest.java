package com.vertyll.freshly.lang.page;

/**
 * A request for a page of results, expressed without Spring Data.
 *
 * <p>
 * A use case takes this and returns a {@link PageResult}; the conversion to and
 * from {@code org.springframework.data.domain.Pageable} happens in the web
 * adapter. Accepting Spring's {@code Pageable} inside the hexagon would put the
 * whole framework on the application layer's classpath in order to express two
 * integers.
 *
 * @param offset how many entries to skip
 * @param limit how many entries to give at most
 */
public record PageRequest(int offset, int limit) {

    public static final int MAX_LIMIT = 100;

    private static final String OFFSET_NEGATIVE = "Offset must not be negative";
    private static final String LIMIT_NOT_POSITIVE = "Limit must be positive";
    private static final String LIMIT_TOO_LARGE = "Limit must not exceed " + MAX_LIMIT;

    public PageRequest {
        if (offset < 0) {
            throw new IllegalArgumentException(OFFSET_NEGATIVE);
        }
        if (limit <= 0) {
            throw new IllegalArgumentException(LIMIT_NOT_POSITIVE);
        }
        if (limit > MAX_LIMIT) {
            throw new IllegalArgumentException(LIMIT_TOO_LARGE);
        }
    }
}
