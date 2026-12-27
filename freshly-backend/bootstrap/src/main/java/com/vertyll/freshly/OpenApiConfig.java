package com.vertyll.freshly;

import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Configuration;

import com.vertyll.freshly.authz.CallerRoles;
import com.vertyll.freshly.lang.page.PageCursor;

@Configuration(proxyBeanMethods = false)
class OpenApiConfig {
    OpenApiConfig() {
        SpringDocUtils.getConfig()
            .addRequestWrapperToIgnore(CallerRoles.class)
            .replaceWithClass(PageCursor.class, String.class);
    }
}
