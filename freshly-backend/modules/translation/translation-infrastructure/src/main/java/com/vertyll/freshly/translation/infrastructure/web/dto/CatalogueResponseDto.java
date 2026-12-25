package com.vertyll.freshly.translation.infrastructure.web.dto;

import java.util.Map;

/** The texts of one language by their keys, in an object so that a field can be added without breaking a client. */
public record CatalogueResponseDto(String language, Map<String, String> entries) {
}
