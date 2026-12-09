package com.jarsolutions.identity.administrator.application.service;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jarsolutions.identity.administrator.application.port.in.AuthenticateAdministratorUseCase;
import com.jarsolutions.identity.directory.application.port.out.LoadTenantAdministratorPort;
import com.jarsolutions.identity.administrator.domain.SignedInAdministrator;
import com.jarsolutions.identity.directory.domain.tenant.TenantAdministrator;
import com.jarsolutions.identity.common.application.port.out.PasswordHasher;
import com.jarsolutions.identity.directory.application.port.out.LoadTenantPort;
import com.jarsolutions.identity.directory.domain.tenant.Tenant;

@Service
@Transactional(readOnly = true)
class AdministratorAuthenticationService implements AuthenticateAdministratorUseCase {

    private final LoadTenantAdministratorPort administrators;
    private final LoadTenantPort tenants;
    private final PasswordHasher passwords;
    /** Checked against when the administrator does not exist, so both cases take the same time. */
    private final String unknownAdministratorHash;

    AdministratorAuthenticationService(
            LoadTenantAdministratorPort administrators, LoadTenantPort tenants, PasswordHasher passwords) {
        this.administrators = administrators;
        this.tenants = tenants;
        this.passwords = passwords;
        this.unknownAdministratorHash = passwords.hash(UUID.randomUUID().toString());
    }

    @Override
    public Optional<SignedInAdministrator> authenticate(String username, String password) {
        String normalized = username == null ? "" : username.strip().toLowerCase(Locale.ROOT);
        Optional<TenantAdministrator> found = administrators.findByUsername(normalized);
        boolean matches = passwords.matches(
                password == null ? "" : password,
                found.map(TenantAdministrator::passwordHash).orElse(unknownAdministratorHash));
        if (found.isEmpty() || !matches || !found.get().enabled()) {
            return Optional.empty();
        }
        TenantAdministrator administrator = found.get();
        Tenant tenant = tenants.findById(administrator.tenantId()).orElseThrow();
        return Optional.of(new SignedInAdministrator(
                administrator.id(), tenant.id(), tenant.name(), administrator.username()));
    }
}
