package com.jarsolutions.identity.directory.application.port.in;

import java.util.UUID;

import jakarta.validation.Valid;

import com.jarsolutions.identity.directory.domain.user.User;
import com.jarsolutions.identity.directory.domain.user.UserConflictException;

/**
 * Creates and changes a tenant's users. Every method throws
 * {@link NotFoundInTenantException} for a user who does not belong to the tenant, and
 * {@link jakarta.validation.ConstraintViolationException} for a command that breaks a
 * validation rule.
 */
public interface ManageUsersUseCase {

    /**
     * Creates an enabled user with the given password, and no access yet.
     *
     * @throws UserConflictException if the username or the email is taken within the tenant
     */
    User create(UUID tenantId, @Valid NewUserCommand command);

    /**
     * Changes the user's email, or removes it. A changed email is no longer verified.
     *
     * @throws UserConflictException if the email is taken within the tenant
     */
    User changeEmail(UUID tenantId, UUID userId, @Valid ChangeEmailCommand command);

    /**
     * Enables or disables the user. A disabled user can no longer sign in, reuse a
     * session or get new tokens, and keeps their access grants.
     */
    User setEnabled(UUID tenantId, UUID userId, boolean enabled);

    void setPassword(UUID tenantId, UUID userId, @Valid SetPasswordCommand command);
}
