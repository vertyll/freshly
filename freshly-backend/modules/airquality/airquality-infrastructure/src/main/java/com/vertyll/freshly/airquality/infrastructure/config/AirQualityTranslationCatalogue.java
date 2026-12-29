package com.vertyll.freshly.airquality.infrastructure.config;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.vertyll.freshly.lang.i18n.TranslationCatalogue;
import com.vertyll.freshly.web.i18n.TranslationFiles;

@Component
public class AirQualityTranslationCatalogue implements TranslationCatalogue {
    private static final String CONTEXT = "airquality";

    @Override
    public String context() {
        return CONTEXT;
    }

    @Override
    public Map<String, Map<String, String>> defaults() {
        return TranslationFiles.defaultsOf(CONTEXT);
    }
}
