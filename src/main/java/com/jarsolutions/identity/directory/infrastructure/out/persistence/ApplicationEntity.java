package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import java.time.Instant;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import com.jarsolutions.identity.directory.domain.application.ClientType;
import com.jarsolutions.identity.directory.domain.application.Protocol;

/**
 * A client registered by a tenant. The database enforces the configuration rules with
 * check constraints: Single Sign-On (SSO) requires {@link Protocol#OIDC},
 * service-to-service requires {@link ClientType#CONFIDENTIAL}, and a
 * {@link ClientType#PUBLIC} client has no secret.
 */
@Entity
@Table(name = "applications")
public class ApplicationEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.RANDOM)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    /** Unique across all tenants: OAuth 2.0 requests carry it without a tenant. */
    @Column(name = "client_id", nullable = false, length = 100)
    private String clientId;

    @Column(name = "client_secret_hash", length = 255)
    private String clientSecretHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "client_type", nullable = false, length = 20)
    private ClientType clientType;

    @Enumerated(EnumType.STRING)
    @Column(name = "protocol", nullable = false, length = 20)
    private Protocol protocol;

    @Column(name = "sso_enabled", nullable = false)
    private boolean ssoEnabled;

    @Column(name = "service_to_service_enabled", nullable = false)
    private boolean serviceToServiceEnabled;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "application_redirect_uris",
            joinColumns = @JoinColumn(name = "application_id", nullable = false))
    private Set<RedirectUri> redirectUris = new HashSet<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ApplicationEntity() {
    }

    public ApplicationEntity(UUID tenantId, String name, String clientId, ClientType clientType, Protocol protocol) {
        this.tenantId = tenantId;
        this.name = name;
        this.clientId = clientId;
        this.clientType = clientType;
        this.protocol = protocol;
    }

    public UUID getId() {
        return id;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getClientId() {
        return clientId;
    }

    public String getClientSecretHash() {
        return clientSecretHash;
    }

    public void setClientSecretHash(String clientSecretHash) {
        this.clientSecretHash = clientSecretHash;
    }

    public ClientType getClientType() {
        return clientType;
    }

    public void setClientType(ClientType clientType) {
        this.clientType = clientType;
    }

    public Protocol getProtocol() {
        return protocol;
    }

    public void setProtocol(Protocol protocol) {
        this.protocol = protocol;
    }

    public boolean isSsoEnabled() {
        return ssoEnabled;
    }

    public void setSsoEnabled(boolean ssoEnabled) {
        this.ssoEnabled = ssoEnabled;
    }

    public boolean isServiceToServiceEnabled() {
        return serviceToServiceEnabled;
    }

    public void setServiceToServiceEnabled(boolean serviceToServiceEnabled) {
        this.serviceToServiceEnabled = serviceToServiceEnabled;
    }

    /** The live collection: add or remove entries to change the stored URIs. */
    public Set<RedirectUri> getRedirectUris() {
        return redirectUris;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    @Override
    public final boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ApplicationEntity that)) {
            return false;
        }
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public final int hashCode() {
        return ApplicationEntity.class.hashCode();
    }
}
