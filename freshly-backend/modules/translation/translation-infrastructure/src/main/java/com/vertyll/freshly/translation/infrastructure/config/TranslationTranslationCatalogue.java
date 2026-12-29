package com.vertyll.freshly.translation.infrastructure.config;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.vertyll.freshly.lang.i18n.TranslationCatalogue;
import com.vertyll.freshly.web.i18n.TranslationFiles;

@Component
public class TranslationTranslationCatalogue implements TranslationCatalogue {
    private static final String CONTEXT = "translation";

    @Override
    public String context() {
        return CONTEXT;
    }

    @Override
    public Map<String, Map<String, String>> defaults() {
        return TranslationFiles.defaultsOf(CONTEXT);
    }
}
