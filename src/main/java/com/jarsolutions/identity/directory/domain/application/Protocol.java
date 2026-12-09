package com.jarsolutions.identity.directory.domain.application;

/** The protocol an application uses for user sign-in. */
public enum Protocol {
    /** OAuth 2.0 (Open Authorization): access tokens only. */
    OAUTH2,
    /** OpenID Connect (OIDC): access tokens and ID tokens. */
    OIDC
}
