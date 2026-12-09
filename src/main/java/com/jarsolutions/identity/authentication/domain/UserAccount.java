package com.jarsolutions.identity.authentication.domain;

import java.util.UUID;

/** A user's sign-in credentials. Whether they may use an application is the directory's decision. */
public record UserAccount(UUID id, UUID tenantId, String username, String passwordHash) {
}
