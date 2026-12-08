package com.jarsolutions.identity.administrator.application.port.in;

import jakarta.validation.Valid;

import com.jarsolutions.identity.administrator.domain.RegistrationConflictException;
import com.jarsolutions.identity.administrator.domain.SignedInAdministrator;

public interface RegisterTenantUseCase {

    /**
     * Creates a tenant and its first, enabled administrator in one transaction.
     *
     * @return the new administrator, ready to be signed in
     * @throws RegistrationConflictException if the tenant name or the username is taken
     * @throws jakarta.validation.ConstraintViolationException if the command breaks a
     *     validation rule
     */
    SignedInAdministrator register(@Valid RegisterTenantCommand command);
}
