package com.jarsolutions.identity.tenant.domain;

import java.util.UUID;

/** The owner of applications, users, and administrators. Names are globally unique. */
public record Tenant(UUID id, String name) {
}
