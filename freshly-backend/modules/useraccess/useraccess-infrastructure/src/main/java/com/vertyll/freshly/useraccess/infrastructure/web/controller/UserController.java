package com.vertyll.freshly.useraccess.infrastructure.web.controller;

import java.util.UUID;

import jakarta.validation.Valid;

import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vertyll.freshly.authz.CallerRoles;
import com.vertyll.freshly.authz.PermissionEvaluator;
import com.vertyll.freshly.lang.page.PagedResponse;
import com.vertyll.freshly.useraccess.application.dto.UserResponse;
import com.vertyll.freshly.useraccess.application.port.inbound.command.UserAccessCommandUseCase;
import com.vertyll.freshly.useraccess.application.port.inbound.query.UserAccessQueryUseCase;
import com.vertyll.freshly.useraccess.application.security.UserAccessPermission;
import com.vertyll.freshly.useraccess.infrastructure.web.dto.CreateUserRequestDto;
import com.vertyll.freshly.useraccess.infrastructure.web.dto.UpdateUserRequestDto;
import com.vertyll.freshly.useraccess.infrastructure.web.dto.UpdateUserRolesRequestDto;
import com.vertyll.freshly.web.http.ETagUtil;
import com.vertyll.freshly.web.http.PageQuery;
import com.vertyll.freshly.web.http.TotalCount;
import com.vertyll.freshly.web.paging.RequestAddress;
import com.vertyll.freshly.web.security.RequireAnyPermission;
import com.vertyll.freshly.web.security.RequirePermission;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@Tag(name = "Users", description = "The people who may use the application")
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private static final String ETAG_DESCRIPTION = "#/components/headers/ETag";
    private static final int USUAL_LIMIT = 20;
    private static final String MERGE_PATCH = "application/merge-patch+json";

    private static final String SUBJECT_CLAIM = "sub";

    private final UserAccessCommandUseCase commands;
    private final UserAccessQueryUseCase queries;
    private final PermissionEvaluator permissions;
    private final RequestAddress address;

    @PostMapping
    @RequirePermission(UserAccessPermission.Values.USERS_CREATE)
    @Operation(summary = "Add the account of a person")
    @ApiResponse(
        responseCode = "201",
        description = "Created",
        useReturnTypeSchema = true,
        headers = {
            @Header(name = HttpHeaders.ETAG, ref = ETAG_DESCRIPTION),
            @Header(name = HttpHeaders.LOCATION, ref = "#/components/headers/Location")
        }
    )
    @ApiResponse(responseCode = "409", description = "The account has been added already.")
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequestDto request) {
        UserResponse body = commands.createUser(request.toCommand());

        return ResponseEntity.created(address.of(body.keycloakUserId()))
            .eTag(ETagUtil.buildWeakETag(body.version()))
            .body(body);
    }

    @GetMapping("/{userId}")
    @RequirePermission(UserAccessPermission.Values.USERS_READ)
    @Operation(summary = "Get a user")
    @ApiResponse(
        responseCode = "200",
        description = "OK",
        useReturnTypeSchema = true,
        headers = {
            @Header(name = HttpHeaders.ETAG, ref = ETAG_DESCRIPTION)
        }
    )
    public ResponseEntity<UserResponse> getUser(@PathVariable UUID userId) {
        UserResponse body = queries.getUser(userId);

        return ResponseEntity.ok().eTag(ETagUtil.buildWeakETag(body.version())).body(body);
    }

    @GetMapping
    @RequirePermission(UserAccessPermission.Values.USERS_READ)
    @Operation(summary = "Get the users by pages")
    public PagedResponse<UserResponse> listUsers(
        @Valid PageQuery page,
        @RequestHeader(name = TotalCount.PREFER, required = false) @Nullable String prefer
    ) {
        return queries.listUsers(page.toPageRequest(USUAL_LIMIT, prefer));
    }

    @PatchMapping(
        path = "/{userId}",
        consumes = {
            MERGE_PATCH,
            MediaType.APPLICATION_JSON_VALUE
        }
    )
    @RequireAnyPermission(
        {
            UserAccessPermission.Values.USERS_ACTIVATE,
            UserAccessPermission.Values.USERS_DEACTIVATE
        }
    )
    @Operation(summary = "Activate or deactivate a user")
    @ApiResponse(
        responseCode = "200",
        description = "OK",
        useReturnTypeSchema = true,
        headers = {
            @Header(name = HttpHeaders.ETAG, ref = ETAG_DESCRIPTION)
        }
    )
    @ApiResponse(responseCode = "409", description = "The account belongs to the caller, who cannot deactivate it.")
    public ResponseEntity<UserResponse> updateUser(
        @AuthenticationPrincipal Jwt jwt,
        CallerRoles caller,
        @PathVariable UUID userId,
        @Valid @RequestBody UpdateUserRequestDto request,
        @RequestHeader(value = HttpHeaders.IF_MATCH, required = false) @Nullable String ifMatch
    ) {
        boolean active = request.active();
        requirePermission(
            caller,
            active ? UserAccessPermission.Values.USERS_ACTIVATE : UserAccessPermission.Values.USERS_DEACTIVATE
        );

        Long expectedVersion = ETagUtil.parseVersion(ifMatch);
        UserResponse body = active ? commands.activateUser(userId, expectedVersion)
                : commands.deactivateUser(userId, callerId(jwt), expectedVersion);
        return ResponseEntity.ok().eTag(ETagUtil.buildWeakETag(body.version())).body(body);
    }

    @PutMapping("/{userId}/roles")
    @RequirePermission(UserAccessPermission.Values.USERS_MANAGE_ROLES)
    @Operation(summary = "Replace the roles of a user")
    @ApiResponse(
        responseCode = "200",
        description = "OK",
        useReturnTypeSchema = true,
        headers = {
            @Header(name = HttpHeaders.ETAG, ref = ETAG_DESCRIPTION)
        }
    )
    public ResponseEntity<UserResponse> replaceRoles(
        @PathVariable UUID userId,
        @Valid @RequestBody UpdateUserRolesRequestDto request,
        @RequestHeader(value = HttpHeaders.IF_MATCH, required = false) @Nullable String ifMatch
    ) {
        UserResponse body = commands.replaceUserRoles(request.toCommand(userId, ETagUtil.parseVersion(ifMatch)));

        return ResponseEntity.ok().eTag(ETagUtil.buildWeakETag(body.version())).body(body);
    }

    /** The two changes have a permission each, and only the body says which one is asked for. */
    private void requirePermission(CallerRoles caller, String permission) {
        if (!permissions.permits(caller, permission)) {
            throw new AccessDeniedException("The change requires " + permission);
        }
    }

    private static UUID callerId(Jwt jwt) {
        String subject = jwt.getClaimAsString(SUBJECT_CLAIM);
        if (subject == null) {
            throw new AuthenticationCredentialsNotFoundException("Token carries no subject");
        }
        return UUID.fromString(subject);
    }
}
