package com.vertyll.freshly.translation.application.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.vertyll.freshly.i18n.IcuMessages;
import com.vertyll.freshly.lang.error.DomainException;
import com.vertyll.freshly.lang.logging.RecordingUseCaseLogger;
import com.vertyll.freshly.lang.page.PageRequest;
import com.vertyll.freshly.lang.page.PageResult;
import com.vertyll.freshly.translation.application.command.ImportTranslationsCommand;
import com.vertyll.freshly.translation.application.command.ImportedRow;
import com.vertyll.freshly.translation.application.dto.ImportResult;
import com.vertyll.freshly.translation.application.dto.RejectedTranslation;
import com.vertyll.freshly.translation.application.service.command.TranslationImportService;
import com.vertyll.freshly.translation.domain.error.TranslationError;
import com.vertyll.freshly.translation.domain.model.MessageGrammar;
import com.vertyll.freshly.translation.domain.model.TranslationKey;
import com.vertyll.freshly.translation.domain.repository.TranslationRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.assertj.core.api.Assertions.tuple;

class TranslationImportServiceTest {

    private static final MessageGrammar GRAMMAR = new MessageGrammar() {
        @Override
        public Optional<String> rejectionReason(String languageTag, String text) {
            return IcuMessages.validate(languageTag, text);
        }

        @Override
        public Set<String> placeholdersOf(String languageTag, String text) {
            return IcuMessages.argumentsOf(languageTag, text);
        }
    };

    private static final String KEY = "error.auth.tokenExpired";
    private static final String SIZE_KEY = "validation.size";
    private static final String EXPIRED_EN = "This link has expired.";
    private static final String EXPIRED_PL = "Link wygasł.";
    private static final String SIZE_EN = "From {min} to {max} characters.";
    private static final String EDITOR = "mikolaj";

    private InMemoryTranslations translations;
    private TranslationImportService service;

    @BeforeEach
    void setUp() {
        translations = new InMemoryTranslations();
        translations.save(TranslationKey.declare(KEY, "auth", Map.of("en", EXPIRED_EN, "pl", EXPIRED_PL), GRAMMAR));
        translations.save(TranslationKey.declare(SIZE_KEY, "web", Map.of("en", SIZE_EN), GRAMMAR));
        service = new TranslationImportService(translations, GRAMMAR, new RecordingUseCaseLogger());
    }

    @Test
    @DisplayName("a changed cell becomes an override")
    void appliesAnEdit() {
        ImportResult result = importing(row(2, KEY, EXPIRED_EN, "Odnośnik stracił ważność."));

        assertThat(result).isEqualTo(new ImportResult(1, 0));
        assertThat(translations.require(KEY).resolve("pl")).contains("Odnośnik stracił ważność.");
        assertThat(translations.require(KEY).overrides()).containsOnlyKeys("pl");
    }

    @Test
    @DisplayName("a file imported as it was exported changes nothing, a text without a translation included")
    void roundTripChangesNothing() {
        ImportResult result = importing(row(2, KEY, EXPIRED_EN, EXPIRED_PL), row(3, SIZE_KEY, SIZE_EN, ""));

        assertThat(result).isEqualTo(new ImportResult(0, 2));
        assertThat(translations.require(KEY).overrides()).isEmpty();
    }

    @Test
    @DisplayName("restoring a cell to the default clears the override")
    void restoringClearsTheOverride() {
        translations.require(KEY).override("pl", "Coś innego.", EDITOR, GRAMMAR);

        assertThat(importing(row(2, KEY, EXPIRED_EN, EXPIRED_PL))).isEqualTo(new ImportResult(1, 0));
        assertThat(translations.require(KEY).overrides()).isEmpty();
    }

    @Test
    @DisplayName("one error keeps the whole file out, and every error is listed with its row, key and language")
    void listsEverythingThatIsWrong() {
        assertThat(
            rejectionsOf(
                row(2, KEY, "", "Zostało {count, plural, one{dzień}"),
                row(3, SIZE_KEY, "At most {limit}.", "Od {min} do {max} znaków."),
                row(4, "error.auth.invented", "Anything.", "Cokolwiek."),
                row(5, KEY, EXPIRED_EN, "Odnośnik stracił ważność.")
            )
        ).extracting(
            RejectedTranslation::row,
            RejectedTranslation::key,
            RejectedTranslation::language,
            RejectedTranslation::code
        )
            .containsExactly(
                tuple(2, KEY, "en", "error.translation.blankOverride"),
                tuple(2, KEY, "pl", "error.translation.invalidPattern"),
                tuple(3, SIZE_KEY, "en", "error.translation.unknownPlaceholders"),
                tuple(4, "error.auth.invented", null, "error.translation.keyNotFound"),
                tuple(5, KEY, null, "error.translation.importDuplicateKey")
            );
        assertThat(translations.require(KEY).overrides()).isEmpty();
        assertThat(translations.require(SIZE_KEY).overrides()).isEmpty();
    }

    @Test
    @DisplayName("fills in a language without a default, and takes the text away again")
    void fillsInAMissingLanguage() {
        String key = "error.auth.onlyEnglish";
        translations.saveAll(List.of(TranslationKey.declare(key, "auth", Map.of("en", "Expired."), GRAMMAR)));

        assertThat(importing(row(2, key, "Expired.", "")).updated()).isZero();
        assertThat(importing(row(2, key, "Expired.", "Wygasło.")).updated()).isEqualTo(1);
        assertThat(translations.require(key).resolve("pl")).contains("Wygasło.");
        assertThat(importing(row(2, key, "Expired.", "")).updated()).isEqualTo(1);
        assertThat(translations.require(key).resolve("pl")).isEmpty();
    }

    private static ImportedRow row(int number, String key, String english, String polish) {
        return new ImportedRow(number, key, Map.of("en", english, "pl", polish));
    }

    private ImportResult importing(ImportedRow... rows) {
        return service.importOverrides(new ImportTranslationsCommand(List.of(rows), EDITOR));
    }

    @SuppressWarnings("unchecked")
    private List<RejectedTranslation> rejectionsOf(ImportedRow... rows) {
        DomainException refused = catchThrowableOfType(DomainException.class, () -> importing(rows));
        assertThat(refused.error()).isEqualTo(TranslationError.IMPORT_REJECTED);
        return (List<RejectedTranslation>) refused.params().get("rejections");
    }

    private static final class InMemoryTranslations implements TranslationRepository {
        private final Map<String, TranslationKey> stored = new LinkedHashMap<>();

        TranslationKey require(String key) {
            return stored.get(key);
        }

        @Override
        public TranslationKey save(TranslationKey translationKey) {
            stored.put(translationKey.key(), translationKey);
            return translationKey;
        }

        @Override
        public List<TranslationKey> saveAll(Collection<TranslationKey> translationKeys) {
            translationKeys.forEach(this::save);
            return new ArrayList<>(translationKeys);
        }

        @Override
        public Optional<TranslationKey> findByKey(String key) {
            return Optional.ofNullable(stored.get(key));
        }

        @Override
        public Map<String, TranslationKey> findAllByKeys(Collection<String> keys) {
            Map<String, TranslationKey> found = new LinkedHashMap<>();
            keys.forEach(key -> {
                TranslationKey value = stored.get(key);
                if (value != null) {
                    found.put(key, value);
                }
            });
            return found;
        }

        @Override
        public List<TranslationKey> findByContext(String context) {
            return stored.values().stream().filter(key -> key.context().equals(context)).toList();
        }

        @Override
        public List<TranslationKey> findOrphaned() {
            return stored.values().stream().filter(key -> !key.declared()).toList();
        }

        @Override
        public void deleteByKey(String key) {
            stored.remove(key);
        }

        @Override
        public List<TranslationKey> findAll() {
            return new ArrayList<>(stored.values());
        }

        @Override
        public PageResult<TranslationKey> findAll(PageRequest pageRequest) {
            return PageResult.empty(pageRequest);
        }

        @Override
        public PageResult<TranslationKey> search(String fragment, PageRequest pageRequest) {
            return PageResult.empty(pageRequest);
        }
    }
}
