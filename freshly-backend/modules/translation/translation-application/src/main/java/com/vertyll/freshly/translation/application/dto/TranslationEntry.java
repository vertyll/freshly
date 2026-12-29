package com.vertyll.freshly.translation.application.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.vertyll.freshly.translation.domain.model.TranslationKey;

/** A key with what it says in every language, for those who edit it. */
public record TranslationEntry(String key, String context, List<KeyTranslation> translations, @Nullable Long version) {

    public TranslationEntry {
        translations = List.copyOf(translations);
    }

    public static TranslationEntry from(TranslationKey key, List<String> languages) {
        Map<String, String> defaults = key.defaults();
        Map<String, TranslationKey.LanguageOverride> overrides = key.overrides();
        Map<String, TranslationKey.LanguageOverride> outdated = key.outdatedOverrides();
        List<KeyTranslation> translations = languages.stream()
            .map(
                language -> KeyTranslation.of(
                    language,
                    defaults.getOrDefault(language, ""),
                    overrides.get(language),
                    outdated.containsKey(language)
                )
            )
            .toList();

        return new TranslationEntry(key.key(), key.context(), translations, key.version());
    }

    /**
     * What a key says in one language.
     *
     * @param text what readers get, empty where there is neither an override nor a default
     * @param customized whether an administrator has worded it differently from the default
     * @param overriddenDefault the default an outdated override was written against, which may have been empty
     * @param override who worded it and when, or {@code null} where the default is shown
     */
    public record KeyTranslation(
        String language,
        String text,
        String defaultText,
        boolean customized,
        @Nullable String overriddenDefault,
        @Nullable OverrideDetails override
    ) {

        private static KeyTranslation of(
            String language,
            String defaultText,
            TranslationKey.@Nullable LanguageOverride override,
            boolean outdated
        ) {
            if (override == null) {
                return new KeyTranslation(language, defaultText, defaultText, false, null, null);
            }
            String source = override.sourceDefault() == null ? "" : override.sourceDefault();
            return new KeyTranslation(
                language,
                override.text(),
                defaultText,
                true,
                outdated ? source : null,
                new OverrideDetails(override.author(), override.at())
            );
        }
    }

    public record OverrideDetails(String author, Instant createdAt) {
    }
}
