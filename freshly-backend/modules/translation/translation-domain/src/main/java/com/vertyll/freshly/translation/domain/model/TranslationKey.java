package com.vertyll.freshly.translation.domain.model;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;

import com.vertyll.freshly.lang.error.DomainException;
import com.vertyll.freshly.translation.domain.error.TranslationError;

import static java.util.Objects.requireNonNull;

public final class TranslationKey {
    private static final String KEY_NULL = "Translation key cannot be null";
    private static final String CONTEXT_NULL = "Owning context cannot be null";
    private static final String KEY_PARAM = "key";
    private static final String LANGUAGE_PARAM = "language";

    private static final Pattern SEGMENT_SEPARATOR = Pattern.compile("\\.");
    private static final Pattern FIRST_SEGMENT = Pattern.compile("[a-z][a-zA-Z0-9]*");
    private static final Pattern SEGMENT = Pattern.compile("[a-zA-Z0-9]+");

    private final String key;
    private String context;
    private boolean declared;

    private final Map<String, String> defaults;
    private final Map<String, LanguageOverride> overrides;

    @Nullable
    private final Long version;

    private TranslationKey(
        String key,
        String context,
        boolean declared,
        Map<String, String> defaults,
        Map<String, LanguageOverride> overrides,
        @Nullable Long version
    ) {
        this.key = requireValidKey(key);
        this.context = requireNonNull(context, CONTEXT_NULL);
        this.declared = declared;
        this.defaults = new LinkedHashMap<>(requireNonNull(defaults, "Defaults cannot be null"));
        this.overrides = new LinkedHashMap<>(requireNonNull(overrides, "Overrides cannot be null"));
        this.version = version;
    }

    public static TranslationKey declare(
        String key,
        String context,
        Map<String, String> defaults,
        MessageGrammar grammar
    ) {
        requireRenderable(requireValidKey(key), defaults, grammar);
        return new TranslationKey(key, context, true, defaults, Map.of(), null);
    }

    public static TranslationKey reconstitute(
        String key,
        String context,
        boolean declared,
        Map<String, String> defaults,
        Map<String, LanguageOverride> overrides,
        @Nullable Long version
    ) {
        return new TranslationKey(key, context, declared, defaults, overrides, version);
    }

    public void refreshDefaults(String owningContext, Map<String, String> newDefaults, MessageGrammar grammar) {
        if (!context.equals(owningContext)) {
            throw new DomainException(
                TranslationError.KEY_OWNED_BY_ANOTHER_CONTEXT,
                Map.of(KEY_PARAM, key, "owner", context, "claimant", owningContext)
            );
        }
        requireRenderable(key, newDefaults, grammar);

        defaults.clear();
        defaults.putAll(newDefaults);
        overrides.entrySet().removeIf(entry -> entry.getValue().text().equals(newDefaults.get(entry.getKey())));
        declared = true;
    }

    public void markOrphaned() {
        declared = false;
    }

    public void reassignTo(String newContext) {
        context = requireNonNull(newContext, CONTEXT_NULL);
    }

    public void adoptOverridesFrom(TranslationKey other) {
        other.overrides.forEach(overrides::putIfAbsent);
    }

    /** The same text again is one written against the present default, and the default itself is no override. */
    public void override(String languageTag, String text, String author, MessageGrammar grammar) {
        requireAcceptable(languageTag, text, grammar);

        if (text.equals(defaults.get(languageTag))) {
            overrides.remove(languageTag);
            return;
        }
        overrides.put(languageTag, new LanguageOverride(text, defaults.get(languageTag), author, Instant.now()));
    }

    /** Refuses a text that could not override the default in the language, saying why. */
    public void requireAcceptable(String languageTag, String text, MessageGrammar grammar) {
        SupportedLanguage.require(languageTag);

        if (text.isBlank()) {
            throw new DomainException(TranslationError.BLANK_OVERRIDE, Map.of(KEY_PARAM, key));
        }
        grammar.rejectionReason(languageTag, text).ifPresent(reason -> {
            throw new DomainException(
                TranslationError.INVALID_PATTERN,
                Map.of(KEY_PARAM, key, LANGUAGE_PARAM, languageTag, "reason", reason)
            );
        });
        requireKnownPlaceholders(languageTag, text, grammar);
    }

    public void clearOverride(String languageTag) {
        SupportedLanguage.require(languageTag);

        if (overrides.remove(languageTag) == null) {
            throw new DomainException(
                TranslationError.OVERRIDE_NOT_FOUND,
                Map.of(KEY_PARAM, key, LANGUAGE_PARAM, languageTag)
            );
        }
    }

    public Optional<String> resolve(String languageTag) {
        LanguageOverride override = overrides.get(languageTag);
        if (override != null) {
            return Optional.of(override.text());
        }
        return Optional.ofNullable(defaults.get(languageTag));
    }

    public Map<String, LanguageOverride> staleOverrides() {
        Map<String, LanguageOverride> stale = new LinkedHashMap<>();
        overrides.forEach((language, override) -> {
            if (!Objects.equals(override.sourceDefault(), defaults.get(language))) {
                stale.put(language, override);
            }
        });
        return Map.copyOf(stale);
    }

    /** A key is in a status when any of the languages is. */
    public boolean isIn(TranslationStatus status, Collection<String> languages) {
        return switch (status) {
            case MISSING -> languages.stream().anyMatch(language -> resolve(language).isEmpty());
            case OVERRIDDEN -> !overrides.isEmpty();
            case STALE -> !staleOverrides().isEmpty();
        };
    }

    public String key() {
        return key;
    }

    public String context() {
        return context;
    }

    public boolean declared() {
        return declared;
    }

    public Map<String, String> defaults() {
        return Map.copyOf(defaults);
    }

    public Map<String, LanguageOverride> overrides() {
        return Map.copyOf(overrides);
    }

    @Nullable
    public Long version() {
        return version;
    }

    public record LanguageOverride(String text, @Nullable String sourceDefault, String author, Instant at) {
        public LanguageOverride {
            requireNonNull(text, "Override text cannot be null");
            requireNonNull(author, "Override author cannot be null");
            requireNonNull(at, "Override timestamp cannot be null");
        }
    }

    /**
     * A placeholder nobody fills in would be shown as it is; one left out does no harm. The code fills in the same ones
     * whatever the language, so those of every default count, and a text without a default is still checked.
     */
    private void requireKnownPlaceholders(String languageTag, String text, MessageGrammar grammar) {
        Set<String> unknown = new TreeSet<>(grammar.placeholdersOf(languageTag, text));
        defaults.forEach(
            (defaultLanguage, defaultText) -> unknown.removeAll(grammar.placeholdersOf(defaultLanguage, defaultText))
        );
        if (!unknown.isEmpty()) {
            throw new DomainException(
                TranslationError.UNKNOWN_PLACEHOLDERS,
                Map.of(KEY_PARAM, key, LANGUAGE_PARAM, languageTag, "placeholders", String.join(", ", unknown))
            );
        }
    }

    private static void requireRenderable(String key, Map<String, String> texts, MessageGrammar grammar) {
        if (texts.isEmpty() || texts.values().stream().anyMatch(String::isBlank)) {
            throw new DomainException(TranslationError.TEXT_MISSING, Map.of(KEY_PARAM, key));
        }
        texts.forEach((languageTag, text) -> grammar.rejectionReason(languageTag, text).ifPresent(reason -> {
            throw new DomainException(
                TranslationError.INVALID_PATTERN,
                Map.of(KEY_PARAM, key, LANGUAGE_PARAM, languageTag, "reason", reason)
            );
        }));
    }

    private static String requireValidKey(String candidate) {
        String value = requireNonNull(candidate, KEY_NULL).trim();
        if (!isValidKey(value)) {
            throw new DomainException(TranslationError.INVALID_KEY_FORMAT, Map.of(KEY_PARAM, value));
        }
        return value;
    }

    private static boolean isValidKey(String value) {
        String[] segments = SEGMENT_SEPARATOR.split(value, -1);
        return segments.length > 1 && FIRST_SEGMENT.matcher(segments[0]).matches()
                && Arrays.stream(segments, 1, segments.length).allMatch(segment -> SEGMENT.matcher(segment).matches());
    }
}
