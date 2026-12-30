package com.vertyll.freshly;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.vertyll.freshly.useraccess.application.port.outbound.RoleDirectoryPort;

import com.jayway.jsonpath.JsonPath;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The shape every endpoint keeps to, shown on the users: names, identifiers, pages, changes and refusals. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class UsersApiTest {
    private static final String IDS = "$.items[*].keycloak_user_id";
    private static final String ADMINISTRATOR = "administrator";
    private static final String READER = "reader";
    private static final String MERGE_PATCH = "application/merge-patch+json";

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private RoleDirectoryPort directory;

    @BeforeEach
    void keycloakIssuedTokens() {
        when(jwtDecoder.decode(ADMINISTRATOR)).thenReturn(token(ADMINISTRATOR, "ADMIN"));
        when(jwtDecoder.decode(READER)).thenReturn(token(READER, "USER"));
    }

    @Test
    void aCreatedUserIsNamedByItsWholeAddress() {
        UUID user = UUID.randomUUID();

        MvcTestResult created = create(user);

        assertThat(created).hasStatus(HttpStatus.CREATED).hasHeader("Location", "http://localhost:8080/users/" + user);
        assertThat(created).bodyJson().extractingPath("$.keycloak_user_id").isEqualTo(user.toString());
    }

    @Test
    void aPatchChangesWhetherTheUserIsActive() {
        UUID user = UUID.randomUUID();
        create(user);

        assertThat(patch(user.toString(), ADMINISTRATOR, "{\"active\": false}")).hasStatusOk()
            .bodyJson()
            .extractingPath("$.active")
            .isEqualTo(false);
        verify(directory).setEnabled(user, false);
    }

    @Test
    void aPatchNeedsThePermissionOfTheChangeItAsksFor() {
        UUID user = UUID.randomUUID();
        create(user);

        assertThat(patch(user.toString(), READER, "{\"active\": false}")).hasStatus(HttpStatus.FORBIDDEN);
        verify(directory, never()).setEnabled(any(), anyBoolean());
    }

    @Test
    void anIdentifierThatIsNoneLeadsToNothing() {
        assertThat(get("/users/nobody")).hasStatus(HttpStatus.NOT_FOUND)
            .bodyJson()
            .extractingPath("$.code")
            .isEqualTo("error.common.notFound");
    }

    @Test
    void theLinksLeadFromTheFirstUserToTheLastAndBack() {
        create(UUID.randomUUID());
        create(UUID.randomUUID());
        create(UUID.randomUUID());

        List<String> forward = new ArrayList<>();
        String link = "http://localhost:8080/users?limit=2";
        String last = link;
        while (link != null) {
            String page = follow(link);
            forward.addAll(JsonPath.<List<String>>read(page, IDS));
            last = link;
            link = linkIn(page, "next");
        }
        List<String> backward = new ArrayList<>();
        link = linkIn(follow(last), "last");
        while (link != null) {
            String page = follow(link);
            backward.addAll(0, JsonPath.<List<String>>read(page, IDS));
            link = linkIn(page, "prev");
        }

        assertThat(forward).hasSizeGreaterThanOrEqualTo(3).doesNotHaveDuplicates().isEqualTo(backward);
        assertThat(get("/users?limit=2")).headers()
            .satisfies(headers -> assertThat(headers.getVary()).contains("Prefer"));
        assertThat(get("/users?limit=2")).bodyJson().doesNotHavePath("$.total");
        assertThat(
            mvc.get()
                .uri("/users?limit=2")
                .header("Authorization", "Bearer " + ADMINISTRATOR)
                .header("Prefer", "return=total-count")
        ).hasHeader("Preference-Applied", "return=total-count")
            .bodyJson()
            .extractingPath("$.total")
            .isEqualTo(forward.size());
    }

    @Test
    void aCursorOfNoListIsRefused() {
        assertThat(get("/users?cursor=nonsense")).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void aLimitOutOfRangeIsARejectedField() {
        assertThat(get("/users?limit=101")).hasStatus(HttpStatus.BAD_REQUEST)
            .bodyJson()
            .extractingPath("$.fields[0].field")
            .isEqualTo("limit");
    }

    @ParameterizedTest
    @ValueSource(
        strings = {
            "{\"active\": true, \"roles\": [\"USER\"]}",
            "{\"keycloak_user_id\": null, \"active\": true, \"roles\": [\"USER\"]}"
        }
    )
    void aRequiredFieldLeftOutOrNullIsNamedAsTheClientWouldSendIt(String body) {
        assertThat(
            mvc.post()
                .uri("/users")
                .header("Authorization", "Bearer " + ADMINISTRATOR)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
        ).hasStatus(HttpStatus.BAD_REQUEST)
            .bodyJson()
            .extractingPath("$.fields[0].field")
            .isEqualTo("keycloak_user_id");
    }

    @Test
    void aYesOrNoLeftOutIsRefusedRatherThanTakenForNo() {
        assertThat(
            mvc.post()
                .uri("/users")
                .header("Authorization", "Bearer " + ADMINISTRATOR)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"keycloak_user_id\": \"%s\", \"roles\": [\"USER\"]}".formatted(UUID.randomUUID()))
        ).hasStatus(HttpStatus.BAD_REQUEST).bodyJson().extractingPath("$.fields[0].field").isEqualTo("active");
    }

    private MvcTestResult create(UUID user) {
        return mvc.post()
            .uri("/users")
            .header("Authorization", "Bearer " + ADMINISTRATOR)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"keycloak_user_id\": \"%s\", \"active\": true, \"roles\": [\"USER\"]}".formatted(user))
            .exchange();
    }

    private MvcTestResult patch(String user, String token, String body) {
        return mvc.patch()
            .uri("/users/" + user)
            .header("Authorization", "Bearer " + token)
            .contentType(MERGE_PATCH)
            .content(body)
            .exchange();
    }

    private MvcTestResult get(String uri) {
        return mvc.get().uri(uri).header("Authorization", "Bearer " + ADMINISTRATOR).exchange();
    }

    private static Jwt token(String value, String role) {
        Instant now = Instant.now();
        return Jwt.withTokenValue(value)
            .header("alg", "none")
            .subject(UUID.randomUUID().toString())
            .issuedAt(now)
            .expiresAt(now.plusSeconds(300))
            .claim("realm_access", Map.of("roles", List.of(role)))
            .build();
    }

    /** The page at the address in a link, which begins with the public one. */
    private String follow(String link) {
        assertThat(link).startsWith("http://localhost:8080/users?");
        MvcTestResult page = get(link.substring("http://localhost:8080".length()));
        assertThat(page).hasStatusOk();
        return new String(page.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
    }

    private static @Nullable String linkIn(String page, String name) {
        return JsonPath.<Map<String, @Nullable Object>>read(page, "$").get(name) instanceof String link ? link : null;
    }
}
