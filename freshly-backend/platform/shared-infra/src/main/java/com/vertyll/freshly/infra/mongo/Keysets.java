package com.vertyll.freshly.infra.mongo;

import org.springframework.data.domain.KeysetScrollPosition;
import org.springframework.data.domain.ScrollPosition;

import com.vertyll.freshly.lang.page.PageCursor;

/** Turns a place in a list into the one Spring Data scrolls from. */
public final class Keysets {
    private Keysets() {
    }

    public static KeysetScrollPosition positionOf(PageCursor cursor) {
        return ScrollPosition.of(
            cursor.keys(),
            cursor.backward() ? ScrollPosition.Direction.BACKWARD : ScrollPosition.Direction.FORWARD
        );
    }
}
