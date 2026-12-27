package com.vertyll.freshly;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.vertyll.freshly.web.paging.PagingSettings;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PagingProperties.class)
class PagingConfig {
    @Bean
    PagingSettings pagingSettings(PagingProperties properties) {
        return new PagingSettings(properties.cursorKey(), properties.publicUrl());
    }
}
