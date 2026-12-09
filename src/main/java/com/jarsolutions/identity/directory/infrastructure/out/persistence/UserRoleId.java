package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Primary key of {@code user_roles}. */
@Embeddable
public record UserRoleId(
        @Column(name = "user_id", nullable = false, updatable = false)
        UUID userId,

        @Column(name = "role_id", nullable = false, updatable = false)
        UUID roleId) {
}
