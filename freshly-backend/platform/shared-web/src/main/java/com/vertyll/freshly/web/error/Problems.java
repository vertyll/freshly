package com.vertyll.freshly.web.error;

import java.net.URI;
import java.util.Map;

import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

/**
 * Builds the RFC 9457 problem document this application answers refusals with.
 *
 * <p>
 * One place decides the shape, so a refusal from any module looks the same to a
 * client and the front-end handles all of them one way. What changes is the key.
 *
 * <p>
 * The members and why each is there:
 *
 * <ul>
 * <li>{@code type} — a URN identifying the problem. Stable, and the thing a client
 * should branch on.
 * <li>{@code code} — the bare catalogue key repeated as an extension member, so a
 * client can look it up without taking the URI apart. Redundant with {@code type}
 * on purpose: parsing a URI to recover a key is the kind of string surgery that
 * breaks when the prefix changes.
 * <li>{@code title} — the status reason phrase. Machine-stable, not translated.
 * <li>{@code instance} — the request URI, so a log line and a report can be matched.
 * </ul>
 *
 * <p>
 * There is no {@code detail}: the client translates {@code code} with the catalogue it already
 * holds, {@code GET /api/translations/{language}}, and interpolates {@code params}. The server
 * states what happened, and the reader's language is the client's concern.
 */
public final class Problems {

    private static final String TYPE_PREFIX = "urn:freshly:error:";
    private static final String CODE = "code";

    private Problems() {
    }

    public static ProblemDetail of(
        HttpStatus status,
        String code,
        @Nullable String instance,
        Map<String, Object> properties
    ) {
        ProblemDetail problem = ProblemDetail.forStatus(status);

        problem.setType(URI.create(TYPE_PREFIX + code));
        problem.setTitle(status.getReasonPhrase());
        problem.setProperty(CODE, code);

        if (instance != null && !instance.isBlank()) {
            problem.setInstance(URI.create(instance));
        }
        properties.forEach(problem::setProperty);

        return problem;
    }
}
