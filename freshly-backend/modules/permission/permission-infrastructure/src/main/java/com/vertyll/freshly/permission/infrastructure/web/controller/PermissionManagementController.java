package com.vertyll.freshly.permission.infrastructure.web.controller;

import jakarta.validation.Valid;

import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vertyll.freshly.authz.CallerRoles;
import com.vertyll.freshly.lang.page.ListResponse;
import com.vertyll.freshly.permission.application.dto.PermissionModuleResponse;
import com.vertyll.freshly.permission.application.dto.RoleAuthorityResponse;
import com.vertyll.freshly.permission.application.port.inbound.command.RoleAuthorityCommandUseCase;
import com.vertyll.freshly.permission.application.port.inbound.query.PermissionQueryUseCase;
import com.vertyll.freshly.permission.application.security.PermissionAdminPermission;
import com.vertyll.freshly.permission.infrastructure.web.dto.ReplaceRoleAuthorityRequestDto;
import com.vertyll.freshly.web.http.ETagUtil;
import com.vertyll.freshly.web.security.RequirePermission;
import com.vertyll.freshly.web.security.ScopedToCaller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@Tag(name = "Permissions", description = "What each role may do")
@RequestMapping("/permissions")
@RequiredArgsConstructor
public class PermissionManagementController {
    private final PermissionQueryUseCase queries;
    private final RoleAuthorityCommandUseCase commands;

    @GetMapping("/me")
    @ScopedToCaller("returns only the calling user's own permissions")
    @Operation(summary = "Get the permissions of the caller")
    public ListResponse<String> myPermissions(CallerRoles caller) {
        return ListResponse.of(queries.permissionsOf(caller));
    }

    @GetMapping("/declared")
    @RequirePermission(PermissionAdminPermission.Values.PERMISSIONS_READ)
    @Operation(summary = "Get every permission the modules declare")
    public ListResponse<PermissionModuleResponse> declaredPermissions() {
        return ListResponse.of(queries.declaredPermissions());
    }

    @GetMapping("/roles")
    @RequirePermission(PermissionAdminPermission.Values.PERMISSIONS_READ)
    @Operation(summary = "Get the roles with their permissions")
    public ListResponse<RoleAuthorityResponse> roles() {
        return ListResponse.of(queries.listRoles());
    }

    @GetMapping("/roles/{role}")
    @RequirePermission(PermissionAdminPermission.Values.PERMISSIONS_READ)
    @Operation(summary = "Get a role with its permissions")
    @ApiResponse(
        responseCode = "200",
        description = "OK",
        useReturnTypeSchema = true,
        headers = {
            @Header(name = HttpHeaders.ETAG, ref = "#/components/headers/ETag")
        }
    )
    public ResponseEntity<RoleAuthorityResponse> role(@PathVariable String role) {
        RoleAuthorityResponse found = queries.roleAuthority(role);

        return ResponseEntity.ok().eTag(ETagUtil.buildWeakETag(found.version())).body(found);
    }

    @PutMapping("/roles/{role}")
    @RequirePermission(PermissionAdminPermission.Values.PERMISSIONS_MANAGE)
    @Operation(summary = "Replace the permissions of a role")
    @ApiResponse(
        responseCode = "200",
        description = "OK",
        useReturnTypeSchema = true,
        headers = {
            @Header(name = HttpHeaders.ETAG, ref = "#/components/headers/ETag")
        }
    )
    public ResponseEntity<RoleAuthorityResponse> replaceRole(
        @PathVariable String role,
        @Valid @RequestBody ReplaceRoleAuthorityRequestDto request,
        @RequestHeader(value = HttpHeaders.IF_MATCH, required = false) @Nullable String ifMatch
    ) {
        RoleAuthorityResponse updated = commands.replace(request.toCommand(role, ETagUtil.parseVersion(ifMatch)));

        return ResponseEntity.ok().eTag(ETagUtil.buildWeakETag(updated.version())).body(updated);
    }

    @DeleteMapping("/roles/{role}")
    @RequirePermission(PermissionAdminPermission.Values.PERMISSIONS_MANAGE)
    @Operation(summary = "Delete the permissions of a role")
    @ApiResponse(responseCode = "204", description = "No Content")
    public ResponseEntity<Void> deleteRole(@PathVariable String role) {
        commands.delete(role);
        return ResponseEntity.noContent().build();
    }
}
