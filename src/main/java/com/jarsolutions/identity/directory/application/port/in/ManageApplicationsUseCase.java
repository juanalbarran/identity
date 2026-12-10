package com.jarsolutions.identity.directory.application.port.in;

import java.util.UUID;

import jakarta.validation.Valid;

import com.jarsolutions.identity.directory.domain.application.ApplicationConflictException;

/**
 * Registers and changes a tenant's applications. Every method throws
 * {@link NotFoundInTenantException} for an application that does not belong to the tenant,
 * and {@link jakarta.validation.ConstraintViolationException} for a command that breaks a
 * validation rule.
 */
public interface ManageApplicationsUseCase {

    /**
     * Registers an application. A confidential client gets a new secret.
     *
     * @throws ApplicationConflictException if the name is taken within the tenant or the
     *     client id is taken
     */
    ApplicationWithSecret create(UUID tenantId, @Valid NewApplicationCommand command);

    /**
     * Changes an application's settings. A client that becomes confidential gets a new
     * secret; one that becomes public loses its secret.
     *
     * @throws ApplicationConflictException if the new name is taken within the tenant
     */
    ApplicationWithSecret update(UUID tenantId, UUID applicationId, @Valid ApplicationSettingsCommand command);

    /**
     * Replaces a confidential client's secret. The old secret stops working at once.
     *
     * @throws com.jarsolutions.identity.directory.domain.application.InvalidApplicationException
     *     for a public client
     */
    ApplicationWithSecret regenerateSecret(UUID tenantId, UUID applicationId);
}
