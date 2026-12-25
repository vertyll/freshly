package com.vertyll.freshly.translation.application.port.inbound.command;

import com.vertyll.freshly.translation.application.command.ImportTranslationsCommand;
import com.vertyll.freshly.translation.application.dto.ImportResult;

public interface TranslationImportUseCase {
    /** Takes every text of the spreadsheet or, when anything in it is wrong, none and names all that is. */
    ImportResult importOverrides(ImportTranslationsCommand command);
}
