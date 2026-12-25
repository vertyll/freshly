package com.vertyll.freshly.useraccess.infrastructure.web.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vertyll.freshly.lang.page.ListResponse;
import com.vertyll.freshly.useraccess.application.port.inbound.query.RoleDirectoryQueryUseCase;
import com.vertyll.freshly.useraccess.application.security.UserAccessPermission;
import com.vertyll.freshly.web.security.RequirePermission;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/roles")
@RequiredArgsConstructor
public class RoleDirectoryController {
    private final RoleDirectoryQueryUseCase roles;

    @GetMapping
    @RequirePermission(UserAccessPermission.Values.USERS_MANAGE_ROLES)
    public ListResponse<String> availableRoles() {
        return ListResponse.of(roles.availableRoles());
    }
}
