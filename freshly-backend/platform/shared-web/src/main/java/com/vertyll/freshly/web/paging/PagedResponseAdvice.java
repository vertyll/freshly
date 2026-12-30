package com.vertyll.freshly.web.paging;

import org.jspecify.annotations.Nullable;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import com.vertyll.freshly.lang.page.PagedResponse;
import com.vertyll.freshly.web.http.TotalCount;

/**
 * Says which preference the page honors (RFC 7240), and tells a cache that a page with the total is not the answer to
 * who did not ask for it.
 */
@RestControllerAdvice
class PagedResponseAdvice implements ResponseBodyAdvice<PagedResponse<?>> {

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return PagedResponse.class.isAssignableFrom(returnType.getParameterType());
    }

    @Override
    public @Nullable PagedResponse<?> beforeBodyWrite(
        @Nullable PagedResponse<?> body,
        MethodParameter returnType,
        MediaType selectedContentType,
        Class<? extends HttpMessageConverter<?>> selectedConverterType,
        ServerHttpRequest request,
        ServerHttpResponse response
    ) {
        response.getHeaders().add(HttpHeaders.VARY, TotalCount.PREFER);
        if (body != null && body.total() != null) {
            response.getHeaders().set(TotalCount.PREFERENCE_APPLIED, TotalCount.PREFERENCE);
        }
        return body;
    }
}
