package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Primary key of {@code role_permissions}. */
@Embeddable
public record RolePermissionId(
        @Column(name = "role_id", nullable = false, updatable = false)
        UUID roleId,

        @Column(name = "permission_id", nullable = false, updatable = false)
        UUID permissionId) {
}
