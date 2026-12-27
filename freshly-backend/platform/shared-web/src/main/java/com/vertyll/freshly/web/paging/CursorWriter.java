package com.vertyll.freshly.web.paging;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.boot.jackson.JacksonComponent;
import org.springframework.web.util.UriComponentsBuilder;

import com.vertyll.freshly.lang.page.PageCursor;

import lombok.RequiredArgsConstructor;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;

/** Writes a cursor as the whole address of the list the request asks for, at the page that starts there. */
@JacksonComponent
@RequiredArgsConstructor
class CursorWriter extends ValueSerializer<PageCursor> {

    private final CursorSeal seal;
    private final PagingSettings settings;
    private final HttpServletRequest request;

    @Override
    public void serialize(PageCursor cursor, JsonGenerator generator, SerializationContext context) {
        UriComponentsBuilder address = UriComponentsBuilder.fromUriString(settings.publicUrl())
            .path(request.getRequestURI())
            .query(request.getQueryString())
            .replaceQueryParam(CursorSeal.CURSOR);
        if (!cursor.equals(PageCursor.FIRST)) {
            address.queryParam(CursorSeal.CURSOR, seal.seal(cursor, request));
        }
        generator.writeString(address.build().toUriString());
    }
}
