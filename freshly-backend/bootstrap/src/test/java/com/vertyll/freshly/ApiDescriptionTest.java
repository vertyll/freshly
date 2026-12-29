package com.vertyll.freshly;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

/** The API's description names paths, parameters and fields as the API itself does. */
@SpringBootTest(properties = "springdoc.api-docs.enabled=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class ApiDescriptionTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void saysWhatAnEndpointAsksForAndHowItRefuses() {
        assertThat(mvc.get().uri("/v3/api-docs")).hasStatusOk().bodyJson().satisfies(description -> {
            assertThat(description).extractingPath("$.paths['/users/{userId}'].patch.security[*].bearerAuth[0]")
                .asArray()
                .containsExactly("users:activate", "users:deactivate");
            assertThat(description).extractingPath("$.paths['/permissions/me'].get.security[*].bearerAuth[0]")
                .asArray()
                .containsExactly("uid");
            assertThat(description).extractingPath("$.paths['/translations/{language}'].get.security")
                .asArray()
                .isEmpty();
            assertThat(description)
                .extractingPath("$.paths['/translations/{language}'].get.responses['200'].headers.ETag")
                .isNotNull();
            assertThat(description)
                .extractingPath(
                    "$.paths['/users'].post.responses['409'].content['application/problem+json'].schema['$ref']"
                )
                .isEqualTo("#/components/schemas/Problem");
        });
    }

    @Test
    void namesTheAnswerOfEveryEndpointBesideItsRefusals() {
        assertThat(mvc.get().uri("/v3/api-docs")).bodyJson()
            .extractingPath("$.paths[*][*].responses")
            .asArray()
            .isNotEmpty()
            .allSatisfy(
                responses -> assertThat(((Map<?, ?>) responses).keySet())
                    .anySatisfy(status -> assertThat(status).asString().startsWith("2"))
            );
    }

    @Test
    void describesHeadersLanguagesAndWhatEachEndpointIsFor() {
        assertThat(mvc.get().uri("/v3/api-docs")).bodyJson().satisfies(description -> {
            assertThat(description).extractingPath("$.paths['/users'].post.responses['201'].headers.ETag['$ref']")
                .isEqualTo("#/components/headers/ETag");
            assertThat(description).extractingPath("$.components.headers.ETag.description").isNotNull();
            assertThat(description).extractingPath("$.components.schemas.KeyTranslation.properties.language.format")
                .isEqualTo("bcp47");
            assertThat(description).extractingPath("$.paths[*][*]")
                .asArray()
                .allSatisfy(operation -> assertThat(((Map<?, ?>) operation).get("summary")).isNotNull());
        });
    }

    @Test
    void aFieldTheApiDoesNotKnowIsRefused() {
        assertThat(
            mvc.put()
                .uri("/translations/common.save/en")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\": \"Keep\", \"tekst\": \"Keep\"}")
        ).hasStatus(HttpStatus.BAD_REQUEST).bodyJson().extractingPath("$.code").isEqualTo("validation.unreadableBody");
    }

    @Test
    void isInSnakeCaseAndWithoutThePrefixOfTheProxy() {
        assertThat(mvc.get().uri("/v3/api-docs")).hasStatusOk()
            .bodyText()
            .contains(
                "\"/users/{userId}\"",
                "\"keycloak_user_id\"",
                "\"radius_km\"",
                "\"default_text\"",
                "\"x-api-id\"",
                "\"x-audience\"",
                "Extensible enum."
            )
            .doesNotContain("\"/api/", "\"keycloakUserId\"", "\"radiusKm\"", "\"defaultText\"");
    }
}
