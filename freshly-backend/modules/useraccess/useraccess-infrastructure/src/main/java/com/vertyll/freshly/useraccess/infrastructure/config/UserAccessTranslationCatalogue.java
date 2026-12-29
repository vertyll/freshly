package com.vertyll.freshly.useraccess.infrastructure.config;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.vertyll.freshly.lang.i18n.TranslationCatalogue;
import com.vertyll.freshly.web.i18n.TranslationFiles;

@Component
public class UserAccessTranslationCatalogue implements TranslationCatalogue {
    private static final String CONTEXT = "useraccess";

    @Override
    public String context() {
        return CONTEXT;
    }

    @Override
    public Map<String, Map<String, String>> defaults() {
        return TranslationFiles.defaultsOf(CONTEXT);
    }
}
