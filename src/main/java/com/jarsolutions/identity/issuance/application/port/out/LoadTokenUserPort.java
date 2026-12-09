package com.jarsolutions.identity.issuance.application.port.out;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.jarsolutions.identity.issuance.domain.token.TokenUser;

/** Finds the user a token is issued for, and what they may do in the application. */
public interface LoadTokenUserPort {

    Optional<TokenUser> findById(UUID id);

    /** Whether the user may get tokens for the application: enabled, and granted access to it. */
    boolean mayUse(UUID userId, UUID applicationId);

    /** The names of the permissions the user holds in the application through their roles. */
    Set<String> permissionNames(UUID userId, UUID applicationId);
}
