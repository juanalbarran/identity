package com.jarsolutions.identity.authentication.infrastructure.in.web;

/**
 * Details attached to a sign-in attempt: the client id of the saved authorization
 * request, {@code null} when the login page was opened without one.
 */
record SignInDetails(String clientId) {
}
