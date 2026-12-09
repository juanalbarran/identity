package com.jarsolutions.identity.directory.application.port.in;

import java.util.Set;
import java.util.UUID;

/** What a user may access and do in a tenant's applications. */
public interface AccessQuery {

    /** Whether the user may use the application: enabled, and granted access to it. */
    AccessStatus accessStatus(UUID userId, UUID applicationId);

    /** The names of the permissions the user holds in the application through their roles. */
    Set<String> permissionNames(UUID userId, UUID applicationId);
}
