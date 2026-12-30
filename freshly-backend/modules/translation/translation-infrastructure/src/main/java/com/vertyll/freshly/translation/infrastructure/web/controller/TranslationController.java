package com.vertyll.freshly.translation.infrastructure.web.controller;

import jakarta.validation.Valid;

import org.jspecify.annotations.Nullable;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vertyll.freshly.lang.page.ListResponse;
import com.vertyll.freshly.lang.page.PagedResponse;
import com.vertyll.freshly.translation.application.dto.TranslationBundle;
import com.vertyll.freshly.translation.application.dto.TranslationEntry;
import com.vertyll.freshly.translation.application.port.inbound.command.TranslationAdminUseCase;
import com.vertyll.freshly.translation.application.port.inbound.query.TranslationQueryUseCase;
import com.vertyll.freshly.translation.application.security.TranslationPermission;
import com.vertyll.freshly.translation.domain.model.SupportedLanguage;
import com.vertyll.freshly.translation.domain.model.TranslationStatus;
import com.vertyll.freshly.translation.infrastructure.resolver.CachedTranslationBundles;
import com.vertyll.freshly.translation.infrastructure.web.dto.CatalogueResponseDto;
import com.vertyll.freshly.translation.infrastructure.web.dto.OverrideTranslationRequestDto;
import com.vertyll.freshly.web.http.ETagUtil;
import com.vertyll.freshly.web.http.PageQuery;
import com.vertyll.freshly.web.http.TotalCount;
import com.vertyll.freshly.web.security.PublicEndpoint;
import com.vertyll.freshly.web.security.RequirePermission;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@Tag(name = "Translations", description = "The texts of the interface")
@RequestMapping("/translations")
@RequiredArgsConstructor
public class TranslationController {
    private static final int USUAL_LIMIT = 50;

    /**
     * Two letters and nothing else, so that the public address does not match the protected ones
     * beside it, such as {@code /orphans}.
     */
    private static final String LANGUAGE_CODE = "/{language:[a-z][a-z]}";

    private final TranslationQueryUseCase queries;
    private final TranslationAdminUseCase admin;
    private final CachedTranslationBundles bundles;

    /** A client asks each time whether the texts have changed, so that a changed one is not shown as it was. */
    @GetMapping(LANGUAGE_CODE)
    @PublicEndpoint("the sign-in page needs its labels before anyone can sign in")
    @Operation(summary = "Get every text in one language")
    @ApiResponse(
        responseCode = "200",
        description = "The texts of the language.",
        useReturnTypeSchema = true,
        headers = {
            @Header(
                name = HttpHeaders.ETAG,
                description = "Changes with the texts.",
                schema = @Schema(type = "string")
            ),
            @Header(
                name = HttpHeaders.CACHE_CONTROL,
                description = "Always no-cache: ask each time, with If-None-Match.",
                schema = @Schema(type = "string")
            )
        }
    )
    @ApiResponse(
        responseCode = "304",
        description = "The texts are as the client has them.",
        content = {
            @Content
        }
    )
    public ResponseEntity<CatalogueResponseDto> bundle(@PathVariable String language) {
        String tag = SupportedLanguage.require(language).tag();
        TranslationBundle bundle = bundles.bundleFor(tag);
        return ResponseEntity.ok()
            .eTag("W/\"" + bundle.etag() + "\"")
            .cacheControl(CacheControl.noCache())
            .body(new CatalogueResponseDto(tag, bundle.messages()));
    }

    @GetMapping("/languages")
    @PublicEndpoint("a client needs the language list to offer a switcher")
    @Operation(summary = "Get the languages the application has")
    public ListResponse<String> supportedLanguages() {
        return ListResponse.of(queries.supportedLanguages());
    }

    @GetMapping
    @RequirePermission(TranslationPermission.Values.TRANSLATIONS_READ)
    @Operation(summary = "Get the translations by pages")
    public PagedResponse<TranslationEntry> list(
        @RequestParam(required = false) @Nullable String q,
        @RequestParam(required = false) @Nullable TranslationStatus status,
        @Valid PageQuery page,
        @RequestHeader(name = TotalCount.PREFER, required = false) @Nullable String prefer
    ) {
        return queries.list(q, status, page.toPageRequest(USUAL_LIMIT, prefer));
    }

    @GetMapping("/orphans")
    @RequirePermission(TranslationPermission.Values.TRANSLATIONS_READ)
    @Operation(summary = "Get the translations whose key the application no longer has")
    public ListResponse<TranslationEntry> orphans() {
        return ListResponse.of(queries.orphans());
    }

    @PutMapping("/{key}/{language}")
    @RequirePermission(TranslationPermission.Values.TRANSLATIONS_EDIT)
    @Operation(summary = "Replace the text of a key in one language")
    @ApiResponse(
        responseCode = "200",
        description = "OK",
        useReturnTypeSchema = true,
        headers = {
            @Header(name = HttpHeaders.ETAG, ref = "#/components/headers/ETag")
        }
    )
    public ResponseEntity<TranslationEntry> override(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable String key,
        @PathVariable String language,
        @Valid @RequestBody OverrideTranslationRequestDto request,
        @RequestHeader(value = HttpHeaders.IF_MATCH, required = false) @Nullable String ifMatch
    ) {
        TranslationEntry updated =
                admin.override(request.toCommand(key, language, JwtAuthor.of(jwt), ETagUtil.parseVersion(ifMatch)));
        bundles.invalidate();

        return ResponseEntity.ok().eTag(ETagUtil.buildWeakETag(updated.version())).body(updated);
    }

    @DeleteMapping("/{key}/{language}")
    @RequirePermission(TranslationPermission.Values.TRANSLATIONS_EDIT)
    @Operation(summary = "Restore the default text of a key in one language")
    @ApiResponse(
        responseCode = "200",
        description = "OK",
        useReturnTypeSchema = true,
        headers = {
            @Header(name = HttpHeaders.ETAG, ref = "#/components/headers/ETag")
        }
    )
    public ResponseEntity<TranslationEntry> clearOverride(@PathVariable String key, @PathVariable String language) {
        TranslationEntry updated = admin.clearOverride(key, language);
        bundles.invalidate();

        return ResponseEntity.ok().eTag(ETagUtil.buildWeakETag(updated.version())).body(updated);
    }
}
