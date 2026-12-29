package com.vertyll.freshly.translation.infrastructure.web.dto;

import org.junit.jupiter.api.Test;

import com.vertyll.freshly.translation.application.command.OverrideTranslationCommand;

import static org.assertj.core.api.Assertions.assertThat;

class OverrideTranslationRequestDtoTest {

    @Test
    void theSpacesAroundATextAreNotKept() {
        OverrideTranslationCommand command =
                new OverrideTranslationRequestDto(" Zapisz ").toCommand("common.save", "pl", "author", null);

        assertThat(command.text()).isEqualTo("Zapisz");
    }
}
