package com.jarsolutions.identity.authentication.domain;

import java.util.UUID;

/** An administrator whose credentials were verified, with the tenant they manage. */
public record SignedInAdministrator(UUID administratorId, UUID tenantId, String tenantName, String username) {
}
