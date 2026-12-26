package com.vertyll.freshly.infra.mongo;

import java.io.Serial;
import java.util.Objects;

import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/** A page that begins at any entry, where Spring Data's own begins only at a multiple of its size. */
public final class OffsetPageRequest extends PageRequest {

    @Serial
    private static final long serialVersionUID = 1L;

    private final int offset;

    private OffsetPageRequest(int offset, int limit, Sort sort) {
        super(offset / limit, limit, sort);
        this.offset = offset;
    }

    public static OffsetPageRequest of(com.vertyll.freshly.lang.page.PageRequest page, Sort sort) {
        return new OffsetPageRequest(page.offset(), page.limit(), sort);
    }

    @Override
    public long getOffset() {
        return offset;
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof OffsetPageRequest page && super.equals(page) && offset == page.offset;
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), offset);
    }
}
