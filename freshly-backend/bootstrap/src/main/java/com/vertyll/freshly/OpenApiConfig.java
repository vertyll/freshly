package com.vertyll.freshly;

import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Configuration;

import com.vertyll.freshly.authz.CallerRoles;
import com.vertyll.freshly.lang.page.PageCursor;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.extensions.Extension;
import io.swagger.v3.oas.annotations.extensions.ExtensionProperty;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;

/**
 * What the description of the API says of the API itself. Its {@code x-api-id} is never changed, and never copied to
 * another API; its version is raised with every change of the API.
 */
@Configuration(proxyBeanMethods = false)
@OpenAPIDefinition(
    info = @Info(
        title = "Freshly API",
        version = "2.1.0",
        description = "The quality of the air at the stations, the people who follow it and the translations",
        contact = @Contact(name = "Vertyll", url = "https://github.com/vertyll/freshly"),
        extensions = @Extension(
            properties = {
                @ExtensionProperty(name = "x-api-id", value = "71d92786-2aee-46dd-9167-44e220106db7"),
                @ExtensionProperty(name = "x-audience", value = "component-internal")
            }
        )
    )
)
@SecurityScheme(
    name = OperationDescriptions.BEARER,
    description = "An access token of Keycloak; the browser is signed in by its session cookie instead",
    type = SecuritySchemeType.HTTP,
    scheme = "bearer",
    bearerFormat = "JWT"
)
class OpenApiConfig {
    OpenApiConfig() {
        SpringDocUtils.getConfig()
            .addRequestWrapperToIgnore(CallerRoles.class)
            .replaceWithClass(PageCursor.class, String.class);
    }
}
