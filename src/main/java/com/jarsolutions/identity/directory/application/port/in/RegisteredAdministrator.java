package com.jarsolutions.identity.directory.application.port.in;

import java.util.UUID;

/** The first administrator of a newly registered tenant. */
public record RegisteredAdministrator(UUID administratorId, UUID tenantId, String tenantName, String username) {
}
