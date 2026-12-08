package com.jarsolutions.identity.application.infrastructure.out.persistence;

/** Values of {@code application_redirect_uris.type}; must match {@code ck_application_redirect_uris_type}. */
public enum RedirectUriType {
    /** Where the user is sent back after signing in. */
    REDIRECT,
    /** Where the user is sent back after signing out. */
    POST_LOGOUT
}
