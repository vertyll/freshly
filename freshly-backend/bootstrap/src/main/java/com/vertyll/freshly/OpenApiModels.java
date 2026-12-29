package com.vertyll.freshly;

import java.util.Set;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.vertyll.freshly.airquality.domain.model.AirQualityLevel;

import io.swagger.v3.core.converter.ModelConverter;
import io.swagger.v3.core.jackson.ModelResolver;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

/** Names the fields in the API's description as the API writes them; springdoc reads the models with its own mapper. */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty("springdoc.api-docs.enabled")
class OpenApiModels {

    @Bean
    ModelResolver modelResolver() {
        return new ModelResolver(
            JsonMapper.builder().propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE).build()
        ).openapi31(true);
    }

    /** The values of these may grow without the API being broken; a client has a default for one it does not know. */
    @Bean
    ModelConverter openEnumerations() {
        return new OpenEnumerations(Set.of(AirQualityLevel.class));
    }

    @Bean
    OperationDescriptions operationDescriptions() {
        return new OperationDescriptions();
    }
}
