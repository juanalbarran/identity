package com.jarsolutions.identity.directory.domain.access;

/** Whether a user may use an application: sign in to it, or get tokens for it. */
public enum AccessDecision {
    ALLOWED,
    /** The user is disabled, whatever access they were granted. */
    USER_DISABLED,
    /** The user is enabled but was not granted access to the application. */
    NOT_GRANTED
}
