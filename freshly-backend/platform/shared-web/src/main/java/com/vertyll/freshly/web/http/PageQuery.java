package com.vertyll.freshly.web.http;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.jspecify.annotations.Nullable;

import com.vertyll.freshly.lang.page.PageRequest;

/**
 * The part of a list a client asks for in the query, before it becomes a {@link PageRequest}.
 *
 * <p>
 * Validated here, so a limit out of range answers as any other rejected field does, rather
 * than as the {@code IllegalArgumentException} the request type protects itself with.
 *
 * @param offset how many entries to skip, none by default
 * @param limit how many entries to give at most; each list has its own usual number
 */
public record PageQuery(@Nullable @Min(0) Integer offset, @Nullable @Min(1) @Max(PageRequest.MAX_LIMIT) Integer limit) {
    public PageRequest toPageRequest(int usualLimit) {
        return new PageRequest(offset == null ? 0 : offset, limit == null ? usualLimit : limit);
    }
}
