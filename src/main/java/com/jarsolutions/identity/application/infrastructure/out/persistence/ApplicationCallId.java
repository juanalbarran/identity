package com.jarsolutions.identity.application.infrastructure.out.persistence;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Primary key of {@code application_calls}. */
@Embeddable
public record ApplicationCallId(
        @Column(name = "caller_application_id", nullable = false, updatable = false)
        UUID callerApplicationId,

        @Column(name = "target_application_id", nullable = false, updatable = false)
        UUID targetApplicationId) {
}
