package com.vertyll.freshly.translation.application.command;

import java.util.List;

public record ImportTranslationsCommand(List<ImportedRow> rows, String importedBy) {

    public ImportTranslationsCommand {
        rows = List.copyOf(rows);
    }
}
