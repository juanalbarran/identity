package com.jarsolutions.identity.authentication.domain;

/** Why a sign-in was refused. */
public enum SignInRejection {
    /** The request names no application, or one that does not exist. */
    UNKNOWN_CLIENT,
    /** Unknown username or wrong password; the two are never told apart. */
    BAD_CREDENTIALS,
    /** The credentials are right, but the user is disabled. */
    DISABLED,
    /** The credentials are right, but the user has no access to the application. */
    NO_ACCESS
}
