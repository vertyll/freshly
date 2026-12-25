package com.vertyll.freshly.translation.application.dto;

import java.util.Map;

import org.jspecify.annotations.Nullable;

/** What is wrong with a row of a spreadsheet; without a language, it concerns the whole row. */
public record RejectedTranslation(
    int row,
    String key,
    @Nullable String language,
    String code,
    Map<String, Object> params
) {
    public RejectedTranslation {
        params = Map.copyOf(params);
    }
}
