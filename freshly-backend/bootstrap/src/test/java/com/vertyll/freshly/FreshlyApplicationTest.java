package com.vertyll.freshly;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class FreshlyApplicationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void startsAndReportsHealthy() throws Exception {
        mockMvc.perform(get("/actuator/health/readiness"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void servesPublicEndpointsWithoutToken() throws Exception {
        mockMvc.perform(get("/api/translations/languages"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items").isArray());
    }

    @Test
    void servesTheTextsOfOneLanguageWithoutTokenAndNothingBesideThem() throws Exception {
        mockMvc.perform(get("/api/translations/pl")).andExpect(status().isOk());
        mockMvc.perform(get("/api/translations?status=STALE")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/translations/orphans")).andExpect(status().isUnauthorized());
    }

    @Test
    void refusesWithACodeTheClientTranslates() throws Exception {
        mockMvc.perform(get("/api/users"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("error.security.unauthenticated"))
            .andExpect(jsonPath("$.detail").doesNotExist());
    }

    @Test
    void servesTheLegalPagesWithoutToken() throws Exception {
        mockMvc.perform(get("/legal/terms.html")).andExpect(status().isOk());
        mockMvc.perform(get("/legal/privacy.html")).andExpect(status().isOk());
    }

    @Test
    void rejectsProtectedEndpointsWithoutToken() throws Exception {
        mockMvc.perform(get("/api/users")).andExpect(status().isUnauthorized());
    }
}
