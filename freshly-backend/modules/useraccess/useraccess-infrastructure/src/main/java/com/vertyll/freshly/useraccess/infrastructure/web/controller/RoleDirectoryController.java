package com.vertyll.freshly.useraccess.infrastructure.web.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vertyll.freshly.lang.page.ListResponse;
import com.vertyll.freshly.useraccess.application.port.inbound.query.RoleDirectoryQueryUseCase;
import com.vertyll.freshly.useraccess.application.security.UserAccessPermission;
import com.vertyll.freshly.web.security.RequirePermission;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/roles")
@RequiredArgsConstructor
public class RoleDirectoryController {
    private final RoleDirectoryQueryUseCase roles;

    @GetMapping
    @RequirePermission(UserAccessPermission.Values.USERS_MANAGE_ROLES)
    @Operation(summary = "Get the roles a user can be given")
    public ListResponse<String> availableRoles() {
        return ListResponse.of(roles.availableRoles());
    }
}
