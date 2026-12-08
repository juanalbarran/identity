package com.jarsolutions.identity.application.infrastructure.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/** A row of {@code application_redirect_uris}, owned by {@link ApplicationEntity}. */
@Embeddable
public record RedirectUri(
        @Enumerated(EnumType.STRING)
        @Column(name = "type", nullable = false, length = 20)
        RedirectUriType type,

        @Column(name = "uri", nullable = false, length = 2048)
        String uri) {
}
