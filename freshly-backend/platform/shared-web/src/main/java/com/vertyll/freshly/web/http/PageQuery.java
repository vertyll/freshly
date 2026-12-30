package com.vertyll.freshly.web.http;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.jspecify.annotations.Nullable;

import com.vertyll.freshly.lang.page.PageCursor;
import com.vertyll.freshly.lang.page.PageRequest;

/**
 * The part of a list a client asks for in the query, before it becomes a {@link PageRequest}.
 *
 * <p>
 * Validated here, so a limit out of range answers as any other rejected field does, rather
 * than as the {@code IllegalArgumentException} the request type protects itself with.
 *
 * @param cursor where the page starts, from a link of another page; none for the start
 * @param limit how many entries to give at most; each list has its own usual number
 */
public record PageQuery(@Nullable PageCursor cursor, @Nullable @Min(1) @Max(PageRequest.MAX_LIMIT) Integer limit) {
    /**
     * @param prefer the header {@link TotalCount#PREFER}
     */
    public PageRequest toPageRequest(int usualLimit, @Nullable String prefer) {
        return new PageRequest(
            cursor == null ? PageCursor.FIRST : cursor,
            limit == null ? usualLimit : limit,
            TotalCount.isAskedForBy(prefer)
        );
    }
}
