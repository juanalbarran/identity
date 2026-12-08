package com.jarsolutions.identity.application.infrastructure.out.persistence;

/** Values of {@code applications.protocol}; must match {@code ck_applications_protocol}. */
public enum Protocol {
    /** OAuth 2.0 (Open Authorization): access tokens only. */
    OAUTH2,
    /** OpenID Connect (OIDC): also issues ID tokens; required for Single Sign-On (SSO). */
    OIDC
}
