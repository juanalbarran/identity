package com.jarsolutions.identity.directory.domain.user;

import java.util.Objects;
import java.util.UUID;

import com.jarsolutions.identity.directory.domain.access.AccessDecision;

/**
 * A person who signs in to a tenant's applications. Usernames are unique within the
 * tenant; the username and the email are stored in lowercase.
 *
 * @param id {@code null} until the user is stored
 */
public record User(
        UUID id,
        UUID tenantId,
        String username,
        String email,
        boolean emailVerified,
        String passwordHash,
        boolean enabled) {

    /**
     * A new, enabled user, not stored yet. Their email, if any, is not verified.
     *
     * @param email {@code null} for a user without an email
     */
    public static User create(UUID tenantId, String username, String email, String passwordHash) {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(passwordHash, "passwordHash");
        return new User(null, tenantId, username, email, false, passwordHash, true);
    }

    /**
     * Whether the user may use an application they have, or have not, been granted
     * access to. Being disabled wins over any grant.
     */
    public AccessDecision accessTo(boolean granted) {
        if (!enabled) {
            return AccessDecision.USER_DISABLED;
        }
        return granted ? AccessDecision.ALLOWED : AccessDecision.NOT_GRANTED;
    }

    /**
     * The user with another email, or none. A changed email is no longer verified; an
     * unchanged one keeps its state.
     */
    public User withEmail(String newEmail) {
        boolean verified = emailVerified && Objects.equals(email, newEmail);
        return new User(id, tenantId, username, newEmail, verified, passwordHash, enabled);
    }

    public User withPasswordHash(String newPasswordHash) {
        Objects.requireNonNull(newPasswordHash, "newPasswordHash");
        return new User(id, tenantId, username, email, emailVerified, newPasswordHash, enabled);
    }

    /** The user enabled or disabled. A disabled user keeps their access grants. */
    public User withEnabled(boolean newEnabled) {
        return new User(id, tenantId, username, email, emailVerified, passwordHash, newEnabled);
    }
}
