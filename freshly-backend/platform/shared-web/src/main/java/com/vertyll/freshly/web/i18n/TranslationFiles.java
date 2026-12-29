package com.vertyll.freshly.web.i18n;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.util.StringUtils;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.core.json.JsonFactory;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads the default texts a context ships, one file per language: {@code i18n/<context>/<language>.json}.
 *
 * <p>
 * The context is in the path because every module is on one classpath, where two files of
 * the same name would hide one another.
 */
public final class TranslationFiles {
    private static final TypeReference<Map<String, String>> TEXTS = new TypeReference<>() {
    };

    /** Refuses a key written twice in a file, of which the second would silently win. */
    private static final JsonMapper MAPPER =
            JsonMapper.builder(JsonFactory.builder().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build())
                .build();

    private TranslationFiles() {
    }

    /**
     * Key to language tag to text, a key with only the languages that have a text for it.
     *
     * @throws IllegalStateException when the context has no file
     */
    public static Map<String, Map<String, String>> defaultsOf(String context) {
        String location = "classpath*:i18n/" + context + "/*.json";
        Map<String, Map<String, String>> defaults = new TreeMap<>();

        for (Resource file : filesAt(location)) {
            String language = StringUtils.stripFilenameExtension(String.valueOf(file.getFilename()));
            read(file).forEach((key, text) -> defaults.computeIfAbsent(key, _ -> new TreeMap<>()).put(language, text));
        }

        if (defaults.isEmpty()) {
            throw new IllegalStateException("No translations at " + location);
        }
        return defaults;
    }

    private static Resource[] filesAt(String location) {
        try {
            return new PathMatchingResourcePatternResolver().getResources(location);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to look for " + location, e);
        }
    }

    private static Map<String, String> read(Resource file) {
        try (InputStream input = file.getInputStream()) {
            return MAPPER.readValue(input, TEXTS);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read " + file.getDescription(), e);
        }
    }
}
