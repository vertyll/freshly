package com.vertyll.freshly.web.error;

import java.net.URI;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.util.StringUtils;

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
 * <li>{@code type} — the address of the description of this kind of problem, in
 * {@code docs/problems.md}. Stable, and the thing a client should branch on. A problem
 * that says no more than its status has none, which means {@code about:blank}.
 * <li>{@code title} — a short summary of the kind, or the status reason phrase where the
 * kind has no type. The same every time, not translated.
 * <li>{@code code} — the catalogue key as an extension member, which the client translates.
 * </ul>
 *
 * <p>
 * There is no {@code detail}: the client translates {@code code} with the catalogue it already
 * holds, {@code GET /translations/{language}}, and interpolates {@code params}. The server
 * states what happened, and the reader's language is the client's concern. There is no
 * {@code instance} either: it names one occurrence, which the {@code X-Flow-ID} of the
 * response does already.
 */
public final class Problems {

    public static final String NOT_FOUND = "error.common.notFound";
    public static final String UNEXPECTED_ERROR = "error.common.unexpectedError";
    public static final String UPLOAD_TOO_LARGE = "error.common.uploadTooLarge";
    public static final String UNAUTHENTICATED = "error.security.unauthenticated";
    public static final String ACCESS_DENIED = "error.security.accessDenied";

    /** The codes that say what their status does. */
    private static final Set<String> OF_STATUSES =
            Set.of(NOT_FOUND, UNEXPECTED_ERROR, UPLOAD_TOO_LARGE, UNAUTHENTICATED, ACCESS_DENIED);

    private static final String CODE = "code";
    private static final String DESCRIPTIONS =
            "https://github.com/vertyll/freshly/blob/main/freshly-backend/docs/problems.md#";
    private static final Pattern CATALOG = Pattern.compile("^(error|validation)\\.(common\\.)?");
    private static final Pattern WORD_BOUNDARY = Pattern.compile("\\.|(?<=[a-z0-9])(?=[A-Z])");

    private Problems() {
    }

    public static ProblemDetail of(HttpStatus status, String code, Map<String, Object> properties) {
        ProblemDetail problem = ProblemDetail.forStatus(status);

        // A fault of the application's own is described to nobody outside it.
        if (!OF_STATUSES.contains(code) && status != HttpStatus.INTERNAL_SERVER_ERROR) {
            String title = titleOf(code);
            problem.setType(URI.create(DESCRIPTIONS + title.toLowerCase(Locale.ROOT).replace(' ', '-')));
            problem.setTitle(title);
        }
        problem.setProperty(CODE, code);
        properties.forEach(problem::setProperty);

        return problem;
    }

    /** {@code User already exists} of {@code error.user.alreadyExists}. */
    private static String titleOf(String code) {
        String words = WORD_BOUNDARY.matcher(CATALOG.matcher(code).replaceFirst("")).replaceAll(" ");
        return StringUtils.capitalize(words.toLowerCase(Locale.ROOT));
    }
}
