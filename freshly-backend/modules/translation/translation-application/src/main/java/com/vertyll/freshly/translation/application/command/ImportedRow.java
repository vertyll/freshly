package com.vertyll.freshly.translation.application.command;

import java.util.Map;

/** One row of an imported spreadsheet, with its texts by language; a text left out is empty. */
public record ImportedRow(int number, String key, Map<String, String> texts) {
    public ImportedRow {
        texts = Map.copyOf(texts);
    }
}
