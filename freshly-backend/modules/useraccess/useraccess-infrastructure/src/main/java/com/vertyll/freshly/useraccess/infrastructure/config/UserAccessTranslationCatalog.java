package com.vertyll.freshly.useraccess.infrastructure.config;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.vertyll.freshly.lang.i18n.TranslationCatalog;
import com.vertyll.freshly.web.i18n.TranslationFiles;

@Component
public class UserAccessTranslationCatalog implements TranslationCatalog {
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
