package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Primary key of {@code user_application_access}. */
@Embeddable
public record UserApplicationAccessId(
        @Column(name = "user_id", nullable = false, updatable = false)
        UUID userId,

        @Column(name = "application_id", nullable = false, updatable = false)
        UUID applicationId) {
}
