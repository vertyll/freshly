package com.vertyll.freshly.translation.infrastructure.spreadsheet;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import com.vertyll.freshly.lang.error.DomainException;
import com.vertyll.freshly.translation.application.command.ImportedRow;
import com.vertyll.freshly.translation.application.dto.TranslationEntry;
import com.vertyll.freshly.translation.application.dto.TranslationEntry.KeyTranslation;
import com.vertyll.freshly.translation.application.dto.TranslationEntry.OverrideDetails;
import com.vertyll.freshly.translation.domain.error.TranslationError;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TranslationSpreadsheetTest {
    private static final List<String> LANGUAGES = List.of("en", "pl");

    private final TranslationSpreadsheet spreadsheet = new TranslationSpreadsheet();

    private static KeyTranslation byDefault(String language, String text) {
        return new KeyTranslation(language, text, text, false, null, null);
    }

    private static TranslationEntry entry(String key, KeyTranslation english, KeyTranslation polish) {
        return new TranslationEntry(key, "web", List.of(english, polish), 1L);
    }

    private List<ImportedRow> reread(TranslationEntry... entries) {
        byte[] written = spreadsheet.write(LANGUAGES, List.of(entries));
        return spreadsheet.read(new ByteArrayInputStream(written), LANGUAGES);
    }

    private static byte[] workbook(int... rows) throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("translations");
            header(sheet);
            for (int row : rows) {
                sheet.createRow(row).createCell(0).setCellValue("error.key");
            }
            workbook.write(out);
            return out.toByteArray();
        }
    }

    private static void header(Sheet sheet) {
        Row header = sheet.createRow(0);
        List<String> names = List.of("key", "module", "en", "pl");
        for (int column = 0; column < names.size(); column++) {
            header.createCell(column).setCellValue(names.get(column));
        }
    }

    @Test
    void whatIsWrittenIsReadBackWithItsRowNumbers() {
        assertThat(reread(entry("a.key", byDefault("en", "Hello"), byDefault("pl", "Witaj"))))
            .containsExactly(new ImportedRow(2, "a.key", Map.of("en", "Hello", "pl", "Witaj")));
    }

    @Test
    void anOverrideIsWrittenInsteadOfTheDefault() {
        KeyTranslation overridden =
                new KeyTranslation("en", "Hi", "Hello", true, null, new OverrideDetails("editor", Instant.EPOCH));

        assertThat(reread(entry("a.key", overridden, byDefault("pl", "Witaj"))))
            .containsExactly(new ImportedRow(2, "a.key", Map.of("en", "Hi", "pl", "Witaj")));
    }

    @Test
    void aLanguageWithoutTextIsReadAsEmpty() {
        KeyTranslation empty = byDefault("pl", "");

        assertThat(reread(entry("a.key", byDefault("en", "Hello"), empty)))
            .containsExactly(new ImportedRow(2, "a.key", Map.of("en", "Hello", "pl", "")));
    }

    @Test
    void cellsAreTrimmedNumbersReadAsTextAndEmptyRowsSkipped() throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet();
            header(sheet);
            sheet.createRow(1).createCell(2).setCellValue(" ");
            Row row = sheet.createRow(3);
            row.createCell(0).setCellValue("  a.key  ");
            row.createCell(2).setCellValue(12);
            workbook.write(out);

            assertThat(spreadsheet.read(new ByteArrayInputStream(out.toByteArray()), LANGUAGES))
                .containsExactly(new ImportedRow(4, "a.key", Map.of("en", "12", "pl", "")));
        }
    }

    @Test
    void aTextWithoutAKeyIsNotLost() throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet();
            header(sheet);
            sheet.createRow(1).createCell(2).setCellValue("no key");
            workbook.write(out);

            assertThat(spreadsheet.read(new ByteArrayInputStream(out.toByteArray()), LANGUAGES))
                .containsExactly(new ImportedRow(2, "", Map.of("en", "no key", "pl", "")));
        }
    }

    @Test
    void aSheetWithOtherColumnsIsRefused() {
        byte[] englishOnly = spreadsheet.write(List.of("en"), List.of());

        assertThatThrownBy(() -> spreadsheet.read(new ByteArrayInputStream(englishOnly), LANGUAGES))
            .isInstanceOfSatisfying(DomainException.class, e -> {
                assertThat(e.error()).isEqualTo(TranslationError.IMPORT_WRONG_COLUMNS);
                assertThat(e.params()).containsEntry("expected", "key, module, en, pl");
            });
    }

    @Test
    void aSheetOverTheLimitIsRefused() throws IOException {
        byte[] tooLarge = workbook(20_001);

        assertThatThrownBy(() -> spreadsheet.read(new ByteArrayInputStream(tooLarge), LANGUAGES))
            .isInstanceOfSatisfying(
                DomainException.class,
                e -> assertThat(e.error()).isEqualTo(TranslationError.IMPORT_TOO_LARGE)
            );
    }

    @Test
    void theLastRowAllowedIsRead() throws IOException {
        assertThat(spreadsheet.read(new ByteArrayInputStream(workbook(20_000)), LANGUAGES)).hasSize(1);
    }

    @Test
    void aFileThatIsNoWorkbookIsRefused() {
        byte[] text = "key,text".getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> spreadsheet.read(new ByteArrayInputStream(text), LANGUAGES)).isInstanceOfSatisfying(
            DomainException.class,
            e -> assertThat(e.error()).isEqualTo(TranslationError.IMPORT_UNREADABLE)
        );
    }

    @Test
    void aWorkbookWithoutSheetsIsRefused() throws IOException {
        byte[] noSheets;
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            workbook.write(out);
            noSheets = out.toByteArray();
        }

        assertThatThrownBy(() -> spreadsheet.read(new ByteArrayInputStream(noSheets), LANGUAGES))
            .isInstanceOfSatisfying(
                DomainException.class,
                e -> assertThat(e.error()).isEqualTo(TranslationError.IMPORT_UNREADABLE)
            );
    }
}
