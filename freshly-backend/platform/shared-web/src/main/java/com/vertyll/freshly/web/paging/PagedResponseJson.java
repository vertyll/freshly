package com.vertyll.freshly.web.paging;

import org.springframework.boot.jackson.JacksonMixin;

import com.vertyll.freshly.lang.page.PagedResponse;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Leaves out the link to a page there is not, and a total nobody asked for; said here, since {@link PagedResponse}
 * knows no library.
 */
@JacksonMixin(PagedResponse.class)
@JsonInclude(JsonInclude.Include.NON_NULL)
interface PagedResponseJson {
}
