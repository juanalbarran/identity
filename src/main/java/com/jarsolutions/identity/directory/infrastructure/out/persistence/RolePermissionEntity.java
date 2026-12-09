package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import com.jarsolutions.identity.common.infrastructure.out.persistence.LinkEntity;

/** A role grants a permission. Both must belong to {@link #getApplicationId()}. */
@Entity
@Table(name = "role_permissions")
public class RolePermissionEntity extends LinkEntity<RolePermissionId> {

    @EmbeddedId
    private RolePermissionId id;

    @Column(name = "application_id", nullable = false, updatable = false)
    private UUID applicationId;

    protected RolePermissionEntity() {
    }

    public RolePermissionEntity(UUID applicationId, UUID roleId, UUID permissionId) {
        this.id = new RolePermissionId(roleId, permissionId);
        this.applicationId = applicationId;
    }

    @Override
    public RolePermissionId getId() {
        return id;
    }

    public UUID getApplicationId() {
        return applicationId;
    }
}
