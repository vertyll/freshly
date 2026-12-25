package com.vertyll.freshly.translation.application.service.command;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

import com.vertyll.freshly.lang.error.DomainException;
import com.vertyll.freshly.lang.logging.UseCaseLogger;
import com.vertyll.freshly.translation.application.command.ImportTranslationsCommand;
import com.vertyll.freshly.translation.application.command.ImportedRow;
import com.vertyll.freshly.translation.application.dto.ImportResult;
import com.vertyll.freshly.translation.application.dto.RejectedTranslation;
import com.vertyll.freshly.translation.application.port.inbound.command.TranslationImportUseCase;
import com.vertyll.freshly.translation.domain.error.TranslationError;
import com.vertyll.freshly.translation.domain.model.MessageGrammar;
import com.vertyll.freshly.translation.domain.model.SupportedLanguage;
import com.vertyll.freshly.translation.domain.model.TranslationKey;
import com.vertyll.freshly.translation.domain.repository.TranslationRepository;

public class TranslationImportService implements TranslationImportUseCase {
    private final TranslationRepository translations;
    private final MessageGrammar grammar;
    private final UseCaseLogger logger;

    public TranslationImportService(TranslationRepository translations, MessageGrammar grammar, UseCaseLogger logger) {
        this.translations = translations;
        this.grammar = grammar;
        this.logger = logger;
    }

    @Override
    public ImportResult importOverrides(ImportTranslationsCommand command) {
        Map<String, TranslationKey> known =
                translations.findAllByKeys(command.rows().stream().map(ImportedRow::key).collect(Collectors.toSet()));

        List<RejectedTranslation> rejections = rejections(command.rows(), known);
        if (!rejections.isEmpty()) {
            logger.info("Import by {} refused: {} errors", command.importedBy(), rejections.size());
            throw new DomainException(
                TranslationError.IMPORT_REJECTED,
                Map.of("count", rejections.size(), "rejections", rejections)
            );
        }

        List<TranslationKey> updated = new ArrayList<>();
        for (ImportedRow row : command.rows()) {
            TranslationKey key = known.get(row.key());
            Map<String, String> changed = key == null ? Map.of() : changedTexts(row, key);
            if (key != null && !changed.isEmpty()) {
                changed.forEach((language, text) -> apply(key, language, text, command.importedBy()));
                updated.add(key);
            }
        }
        translations.saveAll(updated);

        ImportResult result = new ImportResult(updated.size(), command.rows().size() - updated.size());
        logger
            .info("Import by {}: {} updated, {} unchanged", command.importedBy(), result.updated(), result.unchanged());
        return result;
    }

    private List<RejectedTranslation> rejections(List<ImportedRow> rows, Map<String, TranslationKey> known) {
        List<RejectedTranslation> rejections = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ImportedRow row : rows) {
            TranslationKey key = known.get(row.key());
            boolean repeated = !seen.add(row.key());
            if (repeated) {
                rejections.add(rejected(row, null, TranslationError.IMPORT_DUPLICATE_KEY.key(), Map.of()));
            } else if (key == null) {
                rejections.add(rejected(row, null, TranslationError.KEY_NOT_FOUND.key(), Map.of()));
            } else {
                rejections.addAll(rejectedTexts(row, key));
            }
        }
        return rejections;
    }

    private List<RejectedTranslation> rejectedTexts(ImportedRow row, TranslationKey key) {
        List<RejectedTranslation> rejections = new ArrayList<>();
        changedTexts(row, key).forEach((language, text) -> {
            if (mayStayBlank(key, language, text)) {
                return;
            }
            try {
                key.requireAcceptable(language, text, grammar);
            } catch (DomainException refused) {
                rejections.add(rejected(row, language, refused.error().key(), refused.params()));
            }
        });
        return rejections;
    }

    /** The texts of the row that differ from the catalog, by language, in the order of the columns. */
    private static Map<String, String> changedTexts(ImportedRow row, TranslationKey key) {
        Map<String, String> changed = new LinkedHashMap<>();
        for (String language : SupportedLanguage.tags()) {
            String text = row.texts().getOrDefault(language, "");
            if (!text.equals(key.resolve(language).orElse("").strip())) {
                changed.put(language, text);
            }
        }
        return changed;
    }

    private static boolean mayStayBlank(TranslationKey key, String language, String text) {
        return text.isEmpty() && !key.defaults().containsKey(language);
    }

    private void apply(TranslationKey key, String language, String text, String author) {
        if (text.equals(key.defaults().get(language)) || mayStayBlank(key, language, text)) {
            key.clearOverride(language);
        } else {
            key.override(language, text, author, grammar);
        }
    }

    private static RejectedTranslation rejected(
        ImportedRow row,
        @Nullable String language,
        String code,
        Map<String, Object> params
    ) {
        return new RejectedTranslation(row.number(), row.key(), language, code, params);
    }
}
