package com.jarsolutions.identity.application.infrastructure.out.persistence;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import org.hibernate.annotations.CreationTimestamp;

import com.jarsolutions.identity.common.infrastructure.out.persistence.LinkEntity;

/**
 * "The caller may request a token to call the target", through service-to-service
 * authentication. Both applications must belong to {@link #getTenantId()}, and an
 * application cannot call itself.
 */
@Entity
@Table(name = "application_calls")
public class ApplicationCallEntity extends LinkEntity<ApplicationCallId> {

    @EmbeddedId
    private ApplicationCallId id;

    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ApplicationCallEntity() {
    }

    public ApplicationCallEntity(UUID tenantId, UUID callerApplicationId, UUID targetApplicationId) {
        this.id = new ApplicationCallId(callerApplicationId, targetApplicationId);
        this.tenantId = tenantId;
    }

    @Override
    public ApplicationCallId getId() {
        return id;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
