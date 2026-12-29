package com.vertyll.freshly.permission.application.port.inbound.command;

import java.util.Collection;
import java.util.Map;

import com.vertyll.freshly.authz.StockRole;
import com.vertyll.freshly.permission.application.command.ReplaceRoleAuthorityCommand;
import com.vertyll.freshly.permission.application.dto.RoleAuthorityResponse;

public interface RoleAuthorityCommandUseCase {
    RoleAuthorityResponse replace(ReplaceRoleAuthorityCommand command);

    void delete(String role);

    /** Gives the roles that hold a permission by its old name the new one, and says how many did. */
    int renamePermissions(Map<String, String> newNames);

    int seedStockRoles(Collection<StockRole> stockRoles);
}
