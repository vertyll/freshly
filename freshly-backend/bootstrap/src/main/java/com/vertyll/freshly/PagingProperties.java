package com.vertyll.freshly;

import jakarta.validation.constraints.NotBlank;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import com.vertyll.freshly.web.paging.PagingSettings;

/** See {@link PagingSettings}. */
@Validated
@ConfigurationProperties("application.paging")
record PagingProperties(@NotBlank String cursorKey, @NotBlank String publicUrl) {
}
