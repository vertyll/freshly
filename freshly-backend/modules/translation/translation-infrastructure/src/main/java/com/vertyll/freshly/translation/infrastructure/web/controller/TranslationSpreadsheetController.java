package com.vertyll.freshly.translation.infrastructure.web.controller;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.vertyll.freshly.translation.application.command.ImportTranslationsCommand;
import com.vertyll.freshly.translation.application.command.ImportedRow;
import com.vertyll.freshly.translation.application.dto.ImportResult;
import com.vertyll.freshly.translation.application.port.inbound.command.TranslationImportUseCase;
import com.vertyll.freshly.translation.application.port.inbound.query.TranslationExportUseCase;
import com.vertyll.freshly.translation.application.port.inbound.query.TranslationQueryUseCase;
import com.vertyll.freshly.translation.application.security.TranslationPermission;
import com.vertyll.freshly.translation.infrastructure.resolver.CachedTranslationBundles;
import com.vertyll.freshly.translation.infrastructure.spreadsheet.TranslationSpreadsheet;
import com.vertyll.freshly.web.security.RequirePermission;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@Tag(name = "Translation spreadsheets", description = "Exporting and importing the texts as a spreadsheet")
@RequestMapping("/translations")
@RequiredArgsConstructor
public class TranslationSpreadsheetController {
    private final TranslationExportUseCase exports;
    private final TranslationImportUseCase imports;
    private final TranslationQueryUseCase queries;
    private final TranslationSpreadsheet spreadsheet;
    private final CachedTranslationBundles bundles;

    @GetMapping("/export")
    @RequirePermission(TranslationPermission.Values.TRANSLATIONS_READ)
    @Operation(summary = "Export the translations as a spreadsheet")
    public ResponseEntity<byte[]> export() {
        List<String> languages = queries.supportedLanguages();
        byte[] file = spreadsheet.write(languages, exports.exportRows());

        return ResponseEntity.ok()
            .header(
                HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename(TranslationSpreadsheet.FILE_NAME).build().toString()
            )
            .contentType(MediaType.parseMediaType(TranslationSpreadsheet.CONTENT_TYPE))
            .body(file);
    }

    @PostMapping(path = "/imports", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequirePermission(TranslationPermission.Values.TRANSLATIONS_EDIT)
    @Operation(summary = "Import the translations of a spreadsheet")
    public ImportResult importFile(@AuthenticationPrincipal Jwt jwt, @RequestParam("file") MultipartFile file) {
        List<String> languages = queries.supportedLanguages();
        List<ImportedRow> rows = rowsOf(file, languages);

        ImportResult result = imports.importOverrides(new ImportTranslationsCommand(rows, JwtAuthor.of(jwt)));
        bundles.invalidate();

        return result;
    }

    private List<ImportedRow> rowsOf(MultipartFile file, List<String> languages) {
        try (InputStream input = file.getInputStream()) {
            return spreadsheet.read(input, languages);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
