package com.jarsolutions.identity.common.infrastructure.config;

/**
 * The order of the security filter chains. The first chain whose matcher accepts a
 * request handles it, so the catch-all user sign-in chain comes last.
 */
public final class SecurityChainOrder {

    /** The OAuth 2.0 (Open Authorization) and OpenID Connect (OIDC) endpoints. */
    public static final int AUTHORIZATION_SERVER = 1;
    /** {@code /admin/**}: the admin console, with its own login and session attribute. */
    public static final int ADMIN_CONSOLE = 2;
    /** Everything else, including the user login page. */
    public static final int USER_SIGN_IN = 3;

    private SecurityChainOrder() {
    }
}
