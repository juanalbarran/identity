package com.jarsolutions.identity.issuance.infrastructure.out.persistence;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import com.jarsolutions.identity.issuance.domain.signingkey.SigningKeyStatus;

/**
 * A key that signs tokens. To rotate, {@link #retire(Instant) retire} the active key
 * and save a new {@link SigningKeyStatus#ACTIVE} key in the same transaction: the
 * database allows only one active key.
 */
@Entity
@Table(name = "signing_keys")
public class SigningKeyEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.RANDOM)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** The key id published in the JSON Web Key Set (JWKS). */
    @Column(name = "kid", nullable = false, updatable = false, length = 100)
    private String kid;

    @Column(name = "algorithm", nullable = false, updatable = false, length = 20)
    private String algorithm;

    @Column(name = "public_key", nullable = false, updatable = false, columnDefinition = "text")
    private String publicKey;

    /** Encrypted by the application; never the plain private key. */
    @Column(name = "private_key_encrypted", nullable = false, updatable = false, columnDefinition = "text")
    private String privateKeyEncrypted;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private SigningKeyStatus status = SigningKeyStatus.ACTIVE;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Set exactly when the key is {@link SigningKeyStatus#RETIRED}. */
    @Column(name = "retired_at")
    private Instant retiredAt;

    protected SigningKeyEntity() {
    }

    /** Creates an {@link SigningKeyStatus#ACTIVE} key. */
    public SigningKeyEntity(String kid, String algorithm, String publicKey, String privateKeyEncrypted) {
        this.kid = kid;
        this.algorithm = algorithm;
        this.publicKey = publicKey;
        this.privateKeyEncrypted = privateKeyEncrypted;
    }

    /** Sets the status and the retirement time together, as the database requires. */
    public void retire(Instant when) {
        this.status = SigningKeyStatus.RETIRED;
        this.retiredAt = when;
    }

    public UUID getId() {
        return id;
    }

    public String getKid() {
        return kid;
    }

    public String getAlgorithm() {
        return algorithm;
    }

    public String getPublicKey() {
        return publicKey;
    }

    public String getPrivateKeyEncrypted() {
        return privateKeyEncrypted;
    }

    public SigningKeyStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getRetiredAt() {
        return retiredAt;
    }

    @Override
    public final boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SigningKeyEntity that)) {
            return false;
        }
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public final int hashCode() {
        return SigningKeyEntity.class.hashCode();
    }
}
