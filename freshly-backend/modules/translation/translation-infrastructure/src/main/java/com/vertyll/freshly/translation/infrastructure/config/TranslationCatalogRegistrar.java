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

import com.vertyll.freshly.lang.i18n.TranslationCatalog;
import com.vertyll.freshly.translation.application.port.inbound.command.TranslationRegistrationUseCase;

import lombok.extern.slf4j.Slf4j;

@Configuration
@Slf4j
public class TranslationCatalogRegistrar {

    /** A default nobody could render, or a key two modules declare, stops the application from starting. */
    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE + 10)
    ApplicationRunner registerTranslationCatalogs(
        TranslationRegistrationUseCase registration,
        List<TranslationCatalog> catalogs
    ) {
        return _ -> {
            Set<String> declaredKeys = new HashSet<>();
            int total = 0;

            for (TranslationCatalog catalog : catalogs) {
                Map<String, Map<String, String>> defaults = catalog.defaults();
                total += registration.registerDefaults(catalog.context(), defaults);
                declaredKeys.addAll(defaults.keySet());
            }

            log.info("Registered {} translation keys from {} catalogs", total, catalogs.size());
            registration.markOrphans(declaredKeys);
        };
    }
}
