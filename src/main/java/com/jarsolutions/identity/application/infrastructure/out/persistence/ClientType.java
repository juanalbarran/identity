package com.jarsolutions.identity.application.infrastructure.out.persistence;

/** Values of {@code applications.client_type}; must match {@code ck_applications_client_type}. */
public enum ClientType {
    /** Can keep a secret (server-side application); required for service-to-service calls. */
    CONFIDENTIAL,
    /** Cannot keep a secret (browser or mobile application); has no client secret. */
    PUBLIC
}
