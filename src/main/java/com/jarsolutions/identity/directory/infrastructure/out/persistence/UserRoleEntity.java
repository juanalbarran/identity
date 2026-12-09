package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import org.hibernate.annotations.CreationTimestamp;

import com.jarsolutions.identity.common.infrastructure.out.persistence.LinkEntity;

/**
 * A user holds a role in an application. The role must belong to
 * {@link #getApplicationId()}, and the user must have access to that application.
 */
@Entity
@Table(name = "user_roles")
public class UserRoleEntity extends LinkEntity<UserRoleId> {

    @EmbeddedId
    private UserRoleId id;

    @Column(name = "application_id", nullable = false, updatable = false)
    private UUID applicationId;

    @CreationTimestamp
    @Column(name = "assigned_at", nullable = false, updatable = false)
    private Instant assignedAt;

    protected UserRoleEntity() {
    }

    public UserRoleEntity(UUID applicationId, UUID userId, UUID roleId) {
        this.id = new UserRoleId(userId, roleId);
        this.applicationId = applicationId;
    }

    @Override
    public UserRoleId getId() {
        return id;
    }

    public UUID getApplicationId() {
        return applicationId;
    }

    public Instant getAssignedAt() {
        return assignedAt;
    }
}
