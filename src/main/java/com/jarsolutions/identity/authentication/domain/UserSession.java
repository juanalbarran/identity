package com.jarsolutions.identity.authentication.domain;

/**
 * A browser session in which a user signed in for an application.
 *
 * @param signedInFor the application the user signed in for
 */
public record UserSession(UserAccount user, SignInApplication signedInFor) {

    /**
     * Whether the session may serve an authorization request for {@code target}
     * without signing in again: the application belongs to the user's tenant, and it
     * is the application the session signed in for, or both applications take part in
     * Single Sign-On (SSO). Whether the user may still use {@code target} is checked
     * separately.
     */
    public boolean mayBeReusedFor(SignInApplication target) {
        if (!user.tenantId().equals(target.tenantId())) {
            return false;
        }
        return target.id().equals(signedInFor.id()) || (target.ssoEnabled() && signedInFor.ssoEnabled());
    }
}
