package com.jarsolutions.identity.directory.application.port.in;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.jarsolutions.identity.directory.domain.user.User;

/** The tenant's users, as the admin console lists and shows them. */
public interface UserManagementQuery {

    int PAGE_SIZE = 50;

    /**
     * A page of the tenant's users, sorted by username.
     *
     * @param page counted from 0; a page past the end is empty
     */
    UserPage page(UUID tenantId, int page);

    /** The user, if they exist and belong to the tenant. */
    Optional<User> find(UUID tenantId, UUID userId);

    long count(UUID tenantId);

    /**
     * The ids of the applications the user has been granted access to.
     *
     * @throws NotFoundInTenantException if the user does not belong to the tenant
     */
    Set<UUID> grantedApplicationIds(UUID tenantId, UUID userId);
}
