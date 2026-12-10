package com.jarsolutions.identity.directory.application.port.out;

import java.util.Set;
import java.util.UUID;

public interface LoadAccessPort {

    /** Whether the user has been granted access to the application. */
    boolean hasAccess(UUID userId, UUID applicationId);

    /** The names of the permissions the user holds in the application through their roles. */
    Set<String> permissionNames(UUID userId, UUID applicationId);

    /** The ids of the applications the user has been granted access to. */
    Set<UUID> grantedApplicationIds(UUID userId);
}
