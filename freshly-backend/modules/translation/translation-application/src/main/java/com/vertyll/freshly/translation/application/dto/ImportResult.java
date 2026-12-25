package com.vertyll.freshly.translation.application.dto;

/** How many texts of a spreadsheet differed from the catalog, counted by key, and how many did not. */
public record ImportResult(int updated, int unchanged) {
}
