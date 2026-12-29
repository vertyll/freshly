package com.vertyll.freshly.translation.infrastructure.config;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

import com.vertyll.freshly.lang.i18n.TranslationCatalogue;
import com.vertyll.freshly.translation.application.port.inbound.command.TranslationRegistrationUseCase;

import lombok.extern.slf4j.Slf4j;

@Configuration
@Slf4j
public class TranslationCatalogueRegistrar {

    /** A default nobody could render, or a key two modules declare, stops the application from starting. */
    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE + 10)
    ApplicationRunner registerTranslationCatalogues(
        TranslationRegistrationUseCase registration,
        List<TranslationCatalogue> catalogues
    ) {
        return _ -> {
            Set<String> declaredKeys = new HashSet<>();
            int total = 0;

            for (TranslationCatalogue catalogue : catalogues) {
                Map<String, Map<String, String>> defaults = catalogue.defaults();
                total += registration.registerDefaults(catalogue.context(), defaults);
                declaredKeys.addAll(defaults.keySet());
            }

            log.info("Registered {} translation keys from {} catalogues", total, catalogues.size());
            registration.markOrphans(declaredKeys);
        };
    }
}
