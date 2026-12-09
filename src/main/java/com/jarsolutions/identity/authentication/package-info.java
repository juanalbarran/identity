/**
 * Authentication: proving who someone is. The tenants' users sign in at
 * {@code /login} when an authorization request needs them, and may reuse their
 * session for another application through Single Sign-On (SSO); tenant
 * administrators sign in to the admin console at {@code /admin/login}.
 *
 * <p>It reads users, applications and administrators from the directory through its
 * own outbound ports. Issuance asks it whether a session may be reused
 * ({@code UserSessionGuard}), and the directory's registration page signs a new
 * administrator in through it ({@code SignInAdministratorUseCase}).
 */
package com.jarsolutions.identity.authentication;
