package com.vertyll.freshly.web.i18n;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.vertyll.freshly.lang.i18n.TranslationCatalogue;

/** The texts of the platform itself, which belong to no module. */
@Component
public class PlatformTranslationCatalogue implements TranslationCatalogue {
    private static final String CONTEXT = "platform";

    @Override
    public String context() {
        return CONTEXT;
    }

    @Override
    public Map<String, Map<String, String>> defaults() {
        return TranslationFiles.defaultsOf(CONTEXT);
    }
}
