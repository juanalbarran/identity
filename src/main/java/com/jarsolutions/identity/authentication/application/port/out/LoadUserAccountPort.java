package com.jarsolutions.identity.authentication.application.port.out;

import java.util.Optional;
import java.util.UUID;

import com.jarsolutions.identity.authentication.domain.SignInRejection;
import com.jarsolutions.identity.authentication.domain.UserAccount;

/** Finds the user who is signing in, and whether they may use an application. */
public interface LoadUserAccountPort {

    Optional<UserAccount> findById(UUID id);

    /** {@code username} must already be normalized to lowercase. */
    Optional<UserAccount> findByTenantIdAndUsername(UUID tenantId, String username);

    /** Why the user may not use the application, or empty when they may. */
    Optional<SignInRejection> refusal(UUID userId, UUID applicationId);
}
