package com.jarsolutions.identity.directory.application.port.in;

/** Whether a user may use an application, as the other contexts see it. */
public enum AccessStatus {
    ALLOWED,
    USER_DISABLED,
    NOT_GRANTED,
    UNKNOWN_USER
}
