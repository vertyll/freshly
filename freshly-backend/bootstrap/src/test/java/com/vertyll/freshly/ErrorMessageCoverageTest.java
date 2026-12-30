package com.vertyll.freshly;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import com.vertyll.freshly.authz.PermissionCatalogue;
import com.vertyll.freshly.authz.PermissionDescriptor;
import com.vertyll.freshly.i18n.IcuMessages;
import com.vertyll.freshly.lang.error.DomainError;
import com.vertyll.freshly.lang.error.ErrorKind;
import com.vertyll.freshly.lang.i18n.TranslationCatalogue;
import com.vertyll.freshly.web.error.Problems;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorMessageCoverageTest {

    /** Speaks of a row of an imported spreadsheet, within the problem of the whole file. */
    private static final String OF_A_ROW = "error.translation.importDuplicateKey";

    private final JavaClasses classes =
            new ClassFileImporter().withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.vertyll.freshly");

    @Test
    @DisplayName("every DomainError key has a default")
    void everyErrorKeyHasDefaults() {
        Map<String, Map<String, String>> declared = declaredDefaults();
        Set<DomainError> catalogue = errorCatalogues();

        assertThat(catalogue).as("no error catalogues were discovered, so this test is checking nothing").isNotEmpty();

        List<String> missing = catalogue.stream()
            .flatMap(
                error -> missingDefaults(
                    error.key(),
                    declared.get(error.key()),
                    error.key() + " [no catalogue declares it]"
                ).stream()
            )
            .toList();

        assertThat(missing).as("error keys with no default; add them to the owning module's TranslationCatalogue")
            .isEmpty();
    }

    @Test
    @DisplayName("every kind of problem is described in docs/problems.md")
    void everyKindOfProblemIsDescribed() throws IOException {
        String heading = "## ";
        List<String> described = Files.readAllLines(Path.of("../docs/problems.md"))
            .stream()
            .filter(line -> line.startsWith(heading))
            .map(line -> line.substring(heading.length()))
            .toList();
        Stream<String> ofDomains = errorCatalogues().stream()
            .filter(error -> error.kind() != ErrorKind.MISCONFIGURED && !OF_A_ROW.equals(error.key()))
            .map(DomainError::key);
        Stream<String> ofTheApplication =
                declaredDefaults().keySet().stream().filter(key -> key.startsWith("error.common."));

        List<String> kinds =
                Stream.concat(Stream.of("validation.unreadableBody"), Stream.concat(ofDomains, ofTheApplication))
                    .distinct()
                    .map(key -> Problems.of(HttpStatus.BAD_REQUEST, key, Map.of()))
                    .filter(problem -> problem.getType() != null)
                    .map(ProblemDetail::getTitle)
                    .toList();
        assertThat(described).containsExactlyInAnyOrderElementsOf(kinds);
    }

    @Test
    @DisplayName("no two catalogues declare the same key")
    void keysAreDeclaredOnce() {
        List<String> keys = catalogues().stream().flatMap(catalogue -> catalogue.defaults().keySet().stream()).toList();

        List<String> duplicated =
                keys.stream().filter(key -> keys.stream().filter(key::equals).count() > 1).distinct().toList();

        assertThat(duplicated).isEmpty();
    }

    @Test
    @DisplayName("every declared default is a compilable ICU pattern")
    void everyDefaultCompiles() {
        List<String> broken = new ArrayList<>();

        catalogues().forEach(
            catalogue -> catalogue.defaults()
                .forEach(
                    (key, texts) -> texts.forEach(
                        (language, text) -> IcuMessages.validate(language, text)
                            .ifPresent(reason -> broken.add(key + " [" + language + "]: " + reason))
                    )
                )
        );

        assertThat(broken)
            .as(
                "an unbalanced brace throws when the message is rendered, which is somewhere "
                        + "far from here and usually on an error path"
            )
            .isEmpty();
    }

    @Test
    @DisplayName("a key uses the same placeholders in every language")
    void placeholdersAgreeAcrossLanguages() {
        List<String> mismatched = declaredDefaults().entrySet()
            .stream()
            .filter(entry -> placeholdersByLanguage(entry.getValue()).values().stream().distinct().count() > 1)
            .map(entry -> entry.getKey() + " " + new TreeMap<>(placeholdersByLanguage(entry.getValue())))
            .toList();

        assertThat(mismatched)
            .as(
                "the call site passes one set of arguments; a language naming a different one "
                        + "renders the placeholder literally, and only for the readers of that language"
            )
            .isEmpty();
    }

    @Test
    @DisplayName("every declared permission is named in kebab-case")
    void everyPermissionIsNamedAlike() {
        assertThat(permissionCatalogues()).flatExtracting(PermissionCatalogue::values)
            .isNotEmpty()
            .allSatisfy(name -> assertThat(name).matches("[a-z]+(-[a-z]+)*:[a-z]+(-[a-z]+)*"));
    }

    @Test
    @DisplayName("every declared permission has a description")
    void everyPermissionIsDescribed() {
        Map<String, Map<String, String>> declared = declaredDefaults();
        List<PermissionDescriptor> permissions =
                permissionCatalogues().stream().flatMap(catalogue -> catalogue.permissions().stream()).toList();

        assertThat(permissions).as("no permission catalogues were discovered, so this test is checking nothing")
            .isNotEmpty();

        List<String> missing = permissions.stream()
            .flatMap(
                permission -> missingDefaults(
                    permission.descriptionKey(),
                    declared.get(permission.descriptionKey()),
                    permission.value() + " -> " + permission.descriptionKey()
                ).stream()
            )
            .toList();

        assertThat(missing)
            .as(
                "an administration screen would show these as a bare permission name with no "
                        + "sentence saying what ticking the box does"
            )
            .isEmpty();
    }

    private static List<String> missingDefaults(String key, @Nullable Map<String, String> texts, String undeclared) {
        if (texts == null) {
            return List.of(undeclared);
        }
        return texts.values().stream().allMatch(String::isBlank) ? List.of(key) : List.of();
    }

    private List<PermissionCatalogue> permissionCatalogues() {
        return classes.stream()
            .filter(candidate -> candidate.isAssignableTo(PermissionCatalogue.class))
            .filter(candidate -> !candidate.isInterface())
            .map(JavaClass::reflect)
            .map(ErrorMessageCoverageTest::instantiatePermissions)
            .toList();
    }

    private static PermissionCatalogue instantiatePermissions(Class<?> type) {
        try {
            return (PermissionCatalogue) type.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not instantiate " + type.getName(), e);
        }
    }

    private Map<String, Map<String, String>> declaredDefaults() {
        return catalogues().stream()
            .flatMap(catalogue -> catalogue.defaults().entrySet().stream())
            .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (_, second) -> second));
    }

    private static Map<String, Set<String>> placeholdersByLanguage(Map<String, String> texts) {
        return texts.entrySet()
            .stream()
            .collect(
                Collectors.toMap(Map.Entry::getKey, entry -> IcuMessages.argumentsOf(entry.getKey(), entry.getValue()))
            );
    }

    private List<TranslationCatalogue> catalogues() {
        return classes.stream()
            .filter(candidate -> candidate.isAssignableTo(TranslationCatalogue.class))
            .filter(candidate -> !candidate.isInterface())
            .map(JavaClass::reflect)
            .map(ErrorMessageCoverageTest::instantiate)
            .toList();
    }

    private Set<DomainError> errorCatalogues() {
        return classes.stream()
            .filter(JavaClass::isEnum)
            .filter(candidate -> candidate.isAssignableTo(DomainError.class))
            .map(JavaClass::reflect)
            .flatMap(type -> Arrays.stream(type.getEnumConstants()))
            .map(DomainError.class::cast)
            .collect(Collectors.toUnmodifiableSet());
    }

    private static TranslationCatalogue instantiate(Class<?> type) {
        try {
            return (TranslationCatalogue) type.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                "A TranslationCatalogue must have a no-argument constructor: " + type.getName(),
                e
            );
        }
    }
}
