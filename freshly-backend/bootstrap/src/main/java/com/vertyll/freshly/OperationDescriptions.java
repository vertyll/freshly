package com.vertyll.freshly;

import java.lang.annotation.Annotation;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.method.HandlerMethod;

import com.vertyll.freshly.web.security.PublicEndpoint;
import com.vertyll.freshly.web.security.RequireAnyPermission;
import com.vertyll.freshly.web.security.RequirePermission;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;

/**
 * Says of every endpoint what its annotations already tell: which permissions it asks for, and that it refuses with a
 * problem document. A refusal anyone expects, such as {@code 401} or {@code 404}, is the {@code default} response; one
 * of the endpoint's own is an {@code @ApiResponse} on its method.
 */
final class OperationDescriptions implements OperationCustomizer, OpenApiCustomizer {

    static final String BEARER = "bearerAuth";

    /** Asks for a signed-in person and no permission of theirs, in the words of the Zalando guidelines. */
    private static final String ANYONE_SIGNED_IN = "uid";

    private static final String PROBLEM = "Problem";

    @Override
    public Operation customize(Operation operation, HandlerMethod endpoint) {
        operation.setSecurity(
            permissionsOf(endpoint).stream()
                .map(permission -> new SecurityRequirement().addList(BEARER, permission))
                .toList()
        );
        Map<String, ApiResponse> responses = operation.getResponses();
        responses.forEach((status, response) -> {
            if (status.startsWith("4") || status.startsWith("5")) {
                describeProblem(response);
            }
        });
        responses.put(ApiResponses.DEFAULT, describeProblem(new ApiResponse().description("The request was refused.")));
        return operation;
    }

    @Override
    public void customise(OpenAPI description) {
        description.schema(
            PROBLEM,
            new ObjectSchema().description("A problem document of RFC 9457; what else it carries depends on its code.")
                .addProperty("type", new StringSchema().format("uri-reference"))
                .addProperty("title", new StringSchema())
                .addProperty("status", new IntegerSchema())
                .addProperty("detail", new StringSchema())
                .addProperty("instance", new StringSchema().format("uri-reference"))
                .addProperty("code", new StringSchema().description("The key of the message to show."))
        );
    }

    /** Any one of the permissions is enough; none are named for an endpoint anyone may call. */
    private static List<String> permissionsOf(HandlerMethod endpoint) {
        if (onEndpoint(endpoint, PublicEndpoint.class) != null) {
            return List.of();
        }
        RequirePermission one = onEndpoint(endpoint, RequirePermission.class);
        if (one != null) {
            return List.of(one.value());
        }
        RequireAnyPermission any = onEndpoint(endpoint, RequireAnyPermission.class);
        return any == null ? List.of(ANYONE_SIGNED_IN) : List.of(any.value());
    }

    private static <A extends Annotation> @Nullable A onEndpoint(HandlerMethod endpoint, Class<A> annotation) {
        A onMethod = AnnotatedElementUtils.findMergedAnnotation(endpoint.getMethod(), annotation);
        return onMethod == null ? AnnotatedElementUtils.findMergedAnnotation(endpoint.getBeanType(), annotation)
                : onMethod;
    }

    private static ApiResponse describeProblem(ApiResponse response) {
        return response.content(
            new Content().addMediaType(
                "application/problem+json",
                new MediaType().schema(new Schema<>().$ref("#/components/schemas/" + PROBLEM))
            )
        );
    }
}
