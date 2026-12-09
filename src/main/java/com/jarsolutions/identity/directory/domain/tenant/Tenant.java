package com.jarsolutions.identity.directory.domain.tenant;

import java.util.UUID;

/** The owner of applications, users, and administrators. Names are globally unique. */
public record Tenant(UUID id, String name) {
}
