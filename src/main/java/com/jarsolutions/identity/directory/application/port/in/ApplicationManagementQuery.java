package com.jarsolutions.identity.directory.application.port.in;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.jarsolutions.identity.directory.domain.application.Application;

/** The tenant's applications, as the admin console lists and shows them. */
public interface ApplicationManagementQuery {

    /** The tenant's applications, sorted by name. */
    List<Application> list(UUID tenantId);

    /** The application, if it exists and belongs to the tenant. */
    Optional<Application> find(UUID tenantId, UUID applicationId);

    long count(UUID tenantId);
}
