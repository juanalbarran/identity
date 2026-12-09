package com.jarsolutions.identity.directory.application.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.jarsolutions.identity.common.application.port.out.PasswordHasher;
import com.jarsolutions.identity.directory.application.port.in.RegisterTenantCommand;
import com.jarsolutions.identity.directory.application.port.in.RegisterTenantUseCase;
import com.jarsolutions.identity.directory.application.port.in.RegisteredAdministrator;
import com.jarsolutions.identity.directory.application.port.out.LoadTenantAdministratorPort;
import com.jarsolutions.identity.directory.application.port.out.LoadTenantPort;
import com.jarsolutions.identity.directory.application.port.out.SaveTenantAdministratorPort;
import com.jarsolutions.identity.directory.application.port.out.SaveTenantPort;
import com.jarsolutions.identity.directory.domain.tenant.AdministratorUsernameTakenException;
import com.jarsolutions.identity.directory.domain.tenant.RegistrationConflictException;
import com.jarsolutions.identity.directory.domain.tenant.Tenant;
import com.jarsolutions.identity.directory.domain.tenant.TenantAdministrator;
import com.jarsolutions.identity.directory.domain.tenant.TenantNameTakenException;

@Service
@Validated
class TenantRegistrationService implements RegisterTenantUseCase {

    private final LoadTenantPort loadTenants;
    private final SaveTenantPort saveTenants;
    private final LoadTenantAdministratorPort loadAdministrators;
    private final SaveTenantAdministratorPort saveAdministrators;
    private final PasswordHasher passwords;

    TenantRegistrationService(LoadTenantPort loadTenants, SaveTenantPort saveTenants,
            LoadTenantAdministratorPort loadAdministrators, SaveTenantAdministratorPort saveAdministrators,
            PasswordHasher passwords) {
        this.loadTenants = loadTenants;
        this.saveTenants = saveTenants;
        this.loadAdministrators = loadAdministrators;
        this.saveAdministrators = saveAdministrators;
        this.passwords = passwords;
    }

    @Override
    @Transactional
    public RegisteredAdministrator register(RegisterTenantCommand command) {
        // Checked first so both conflicts are reported at once in the usual case
        boolean tenantNameTaken = loadTenants.existsByName(command.tenantName());
        boolean usernameTaken = loadAdministrators.existsByUsername(command.username());
        if (tenantNameTaken || usernameTaken) {
            throw new RegistrationConflictException(tenantNameTaken, usernameTaken);
        }
        // The unique constraints still decide when two registrations race
        try {
            Tenant tenant = saveTenants.create(command.tenantName());
            TenantAdministrator administrator = saveAdministrators.create(
                    tenant.id(), command.username(), command.email(), passwords.hash(command.password()));
            return new RegisteredAdministrator(administrator.id(), tenant.id(), tenant.name(), administrator.username());
        } catch (TenantNameTakenException e) {
            throw new RegistrationConflictException(true, false);
        } catch (AdministratorUsernameTakenException e) {
            throw new RegistrationConflictException(false, true);
        }
    }
}
