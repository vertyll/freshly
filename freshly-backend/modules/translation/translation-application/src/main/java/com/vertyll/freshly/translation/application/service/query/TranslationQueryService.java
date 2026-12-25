package com.vertyll.freshly.translation.application.service.query;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import org.jspecify.annotations.Nullable;

import com.vertyll.freshly.lang.page.PageRequest;
import com.vertyll.freshly.lang.page.PageResult;
import com.vertyll.freshly.lang.page.PagedResponse;
import com.vertyll.freshly.translation.application.dto.TranslationBundle;
import com.vertyll.freshly.translation.application.dto.TranslationEntry;
import com.vertyll.freshly.translation.application.port.inbound.query.TranslationQueryUseCase;
import com.vertyll.freshly.translation.domain.model.SupportedLanguage;
import com.vertyll.freshly.translation.domain.model.TranslationKey;
import com.vertyll.freshly.translation.domain.model.TranslationStatus;
import com.vertyll.freshly.translation.domain.repository.TranslationRepository;

public class TranslationQueryService implements TranslationQueryUseCase {
    private static final String DIGEST = "SHA-256";
    private static final int ETAG_LENGTH = 16;

    private final TranslationRepository translations;

    public TranslationQueryService(TranslationRepository translations) {
        this.translations = translations;
    }

    @Override
    public TranslationBundle bundleFor(String language) {
        SupportedLanguage supported = SupportedLanguage.require(language);

        Map<String, String> messages = new TreeMap<>();
        for (TranslationKey key : translations.findAll()) {
            key.resolve(supported.tag()).ifPresent(text -> messages.put(key.key(), text));
        }

        return new TranslationBundle(supported.tag(), messages, etagOf(messages));
    }

    @Override
    public Optional<String> resolve(String key, String language) {
        SupportedLanguage supported = SupportedLanguage.require(language);
        return translations.findByKey(key).flatMap(found -> found.resolve(supported.tag()));
    }

    /** Filtered here rather than by the store: the catalog is bounded by the code, and the domain knows a status. */
    @Override
    public PagedResponse<TranslationEntry> list(
        @Nullable String fragment,
        @Nullable TranslationStatus status,
        PageRequest pageRequest
    ) {
        String needle = fragment == null ? "" : fragment.strip().toLowerCase(Locale.ROOT);
        List<TranslationKey> found = translations.findAll()
            .stream()
            .filter(key -> key.key().toLowerCase(Locale.ROOT).contains(needle) || key.context().contains(needle))
            .filter(key -> status == null || key.isIn(status, SupportedLanguage.tags()))
            .toList();
        List<TranslationKey> page =
                found.stream().skip((long) pageRequest.page() * pageRequest.size()).limit(pageRequest.size()).toList();
        return PagedResponse.from(new PageResult<>(page, pageRequest.page(), pageRequest.size(), found.size()))
            .map(this::toEntry);
    }

    @Override
    public List<TranslationEntry> orphans() {
        return translations.findOrphaned().stream().map(this::toEntry).toList();
    }

    @Override
    public List<String> supportedLanguages() {
        return SupportedLanguage.tags();
    }

    private TranslationEntry toEntry(TranslationKey key) {
        return TranslationEntry.from(key, SupportedLanguage.tags());
    }

    private static String etagOf(Map<String, String> messages) {
        StringBuilder joined = new StringBuilder();
        messages.forEach((key, value) -> joined.append(key).append('\u001f').append(value).append('\u001e'));

        try {
            byte[] digest =
                    MessageDigest.getInstance(DIGEST).digest(joined.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest).substring(0, ETAG_LENGTH);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
