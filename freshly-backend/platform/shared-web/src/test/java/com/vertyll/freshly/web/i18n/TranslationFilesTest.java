package com.vertyll.freshly.web.i18n;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import tools.jackson.core.exc.StreamReadException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class TranslationFilesTest {
    @Test
    @DisplayName("a key has the text of every file it is in")
    void mergesTheLanguages() {
        assertThat(TranslationFiles.defaultsOf("sample")).containsExactlyInAnyOrderEntriesOf(
            Map.of(
                "sample.saved",
                Map.of("en", "Saved.", "pl", "Zapisano."),
                "sample.englishOnly",
                Map.of("en", "Only here.")
            )
        );
    }

    @Test
    @DisplayName("a key written twice in a file is refused")
    void refusesDuplicates() {
        assertThatExceptionOfType(StreamReadException.class).isThrownBy(() -> TranslationFiles.defaultsOf("duplicated"))
            .withMessageContaining("sample.saved");
    }

    @Test
    @DisplayName("a context without files is refused")
    void refusesAMissingFolder() {
        assertThatIllegalStateException().isThrownBy(() -> TranslationFiles.defaultsOf("missing"))
            .withMessageContaining("i18n/missing/");
    }
}
