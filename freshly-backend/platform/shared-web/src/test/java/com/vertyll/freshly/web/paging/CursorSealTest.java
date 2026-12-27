package com.vertyll.freshly.web.paging;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;

import com.vertyll.freshly.lang.page.PageCursor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class CursorSealTest {

    private static final PageCursor CURSOR = PageCursor.before(
        Map.of(
            "name",
            "Żółć",
            "measuredAt",
            Instant.parse("2026-12-24T10:15:30.123Z"),
            "id",
            UUID.fromString("0b9f6c1e-3f55-4a35-9d5c-0f1f6f0f7a11")
        )
    );

    private final CursorSeal seal = new CursorSeal(settings(32));

    @Test
    void opensWhatItSealed() {
        assertThat(seal.open(seal.seal(CURSOR, people("sea", "20")), people("sea", "20"))).isEqualTo(CURSOR);
        assertThat(seal.open(seal.seal(PageCursor.LAST, people("sea", "20")), people("sea", "20")))
            .isEqualTo(PageCursor.LAST);
    }

    @Test
    void doesNotShowWhatIsInside() {
        byte[] text = Base64.getUrlDecoder().decode(seal.seal(CURSOR, people("sea", "20")));

        assertThat(new String(text, StandardCharsets.UTF_8)).doesNotContain("name", "Żółć", "2026");
    }

    @Test
    void refusesACursorOfAnotherList() {
        String text = seal.seal(CURSOR, people("sea", "20"));

        assertThatIllegalArgumentException().isThrownBy(() -> seal.open(text, people("mountains", "20")));
        assertThatIllegalArgumentException()
            .isThrownBy(() -> seal.open(text, new MockHttpServletRequest("GET", "/others")));
    }

    @Test
    void thePageMayHaveAnotherSize() {
        assertThat(seal.open(seal.seal(CURSOR, people("sea", "20")), people("sea", "50"))).isEqualTo(CURSOR);
    }

    @ParameterizedTest
    @ValueSource(
        strings = {
            "42",
            "MjAyNi0xMi0yNFQxMDoxNTozMFp8NDI",
            "not base64!"
        }
    )
    void refusesWhatIsNotACursor(String text) {
        assertThatIllegalArgumentException().isThrownBy(() -> seal.open(text, people("sea", "20")));
    }

    @Test
    void needsAKeyOfTheRightLength() {
        PagingSettings shortKey = settings(16);

        assertThatIllegalArgumentException().isThrownBy(() -> new CursorSeal(shortKey));
    }

    @Test
    void aValueItCannotReadBackIsRefused() {
        PageCursor cursor = PageCursor.after(Map.of("verified", true));

        assertThatIllegalArgumentException().isThrownBy(() -> seal.seal(cursor, people("sea", "20")));
    }

    private static MockHttpServletRequest people(String search, String limit) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/people");
        request.setParameter("q", search);
        request.setParameter("limit", limit);
        return request;
    }

    private static PagingSettings settings(int keyBytes) {
        return new PagingSettings(Base64.getEncoder().encodeToString(new byte[keyBytes]), "https://freshly.example");
    }
}
