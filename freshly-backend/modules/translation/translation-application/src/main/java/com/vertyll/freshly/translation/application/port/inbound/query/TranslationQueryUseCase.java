package com.vertyll.freshly.translation.application.port.inbound.query;

import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.vertyll.freshly.lang.page.PageRequest;
import com.vertyll.freshly.lang.page.PagedResponse;
import com.vertyll.freshly.translation.application.dto.TranslationBundle;
import com.vertyll.freshly.translation.application.dto.TranslationEntry;
import com.vertyll.freshly.translation.domain.model.TranslationStatus;

public interface TranslationQueryUseCase {
    TranslationBundle bundleFor(String language);

    Optional<String> resolve(String key, String language);

    /** The entries whose key or context holds the fragment, in the status when one is given. */
    PagedResponse<TranslationEntry> list(
        @Nullable String fragment,
        @Nullable TranslationStatus status,
        PageRequest pageRequest
    );

    List<TranslationEntry> orphans();

    List<String> supportedLanguages();
}
