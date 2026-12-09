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
 * A user may access an application. The user and the application must belong to
 * {@link #getTenantId()}. Deleting this row also deletes the user's roles in the
 * application.
 */
@Entity
@Table(name = "user_application_access")
public class UserApplicationAccessEntity extends LinkEntity<UserApplicationAccessId> {

    @EmbeddedId
    private UserApplicationAccessId id;

    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @CreationTimestamp
    @Column(name = "granted_at", nullable = false, updatable = false)
    private Instant grantedAt;

    protected UserApplicationAccessEntity() {
    }

    public UserApplicationAccessEntity(UUID tenantId, UUID userId, UUID applicationId) {
        this.id = new UserApplicationAccessId(userId, applicationId);
        this.tenantId = tenantId;
    }

    @Override
    public UserApplicationAccessId getId() {
        return id;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public Instant getGrantedAt() {
        return grantedAt;
    }
}
