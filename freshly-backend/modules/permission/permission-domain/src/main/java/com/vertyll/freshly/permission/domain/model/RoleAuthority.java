package com.vertyll.freshly.permission.domain.model;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

import com.vertyll.freshly.lang.error.DomainException;
import com.vertyll.freshly.permission.domain.error.PermissionError;

import static java.util.Objects.requireNonNull;

public final class RoleAuthority {
    private static final String ROLE_NULL = "Role cannot be null";
    private static final String PERMISSIONS_NULL = "Permissions cannot be null";

    private final String role;
    private boolean unrestricted;

    private final Set<String> permissions;
    @Nullable
    private final Long version;

    private RoleAuthority(String role, boolean unrestricted, Set<String> permissions, @Nullable Long version) {
        this.role = normalize(role);
        this.unrestricted = unrestricted;
        this.permissions = new LinkedHashSet<>(requireNonNull(permissions, PERMISSIONS_NULL));
        this.version = version;
    }

    public static RoleAuthority create(String role, boolean unrestricted, Set<String> permissions) {
        return new RoleAuthority(role, unrestricted, permissions, null);
    }

    public static RoleAuthority reconstitute(
        String role,
        boolean unrestricted,
        Set<String> permissions,
        @Nullable Long version
    ) {
        return new RoleAuthority(role, unrestricted, permissions, version);
    }

    public void replaceWith(boolean nowUnrestricted, Set<String> newPermissions) {
        requireNonNull(newPermissions, PERMISSIONS_NULL);

        unrestricted = nowUnrestricted;
        permissions.clear();
        permissions.addAll(newPermissions);
    }

    /** Gives the role the new name of each permission it holds by an old one, and says whether it held any. */
    public boolean rename(Map<String, String> newNames) {
        Set<String> renamed = permissions.stream()
            .map(permission -> newNames.getOrDefault(permission, permission))
            .collect(Collectors.toCollection(LinkedHashSet::new));
        if (renamed.equals(permissions)) {
            return false;
        }
        permissions.clear();
        permissions.addAll(renamed);
        return true;
    }

    public boolean holdsNothing() {
        return !unrestricted && permissions.isEmpty();
    }

    public String role() {
        return role;
    }

    public boolean unrestricted() {
        return unrestricted;
    }

    public Set<String> permissions() {
        return Set.copyOf(permissions);
    }

    @Nullable
    public Long version() {
        return version;
    }

    public static String normalize(String candidate) {
        String value = requireNonNull(candidate, ROLE_NULL).trim();
        if (value.isEmpty()) {
            throw new DomainException(PermissionError.BLANK_ROLE);
        }
        return value.toUpperCase(Locale.ROOT);
    }
}
