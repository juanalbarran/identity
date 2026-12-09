package com.jarsolutions.identity.authentication.application.service;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jarsolutions.identity.authentication.application.port.in.AuthenticateAdministratorUseCase;
import com.jarsolutions.identity.authentication.application.port.out.LoadAdministratorAccountPort;
import com.jarsolutions.identity.authentication.domain.AdministratorAccount;
import com.jarsolutions.identity.authentication.domain.SignedInAdministrator;
import com.jarsolutions.identity.common.application.port.out.PasswordHasher;

@Service
@Transactional(readOnly = true)
class AdministratorAuthenticationService implements AuthenticateAdministratorUseCase {

    private final LoadAdministratorAccountPort administrators;
    private final PasswordHasher passwords;
    /** Checked against when the administrator does not exist, so both cases take the same time. */
    private final String unknownAdministratorHash;

    AdministratorAuthenticationService(LoadAdministratorAccountPort administrators, PasswordHasher passwords) {
        this.administrators = administrators;
        this.passwords = passwords;
        this.unknownAdministratorHash = passwords.hash(UUID.randomUUID().toString());
    }

    @Override
    public Optional<SignedInAdministrator> authenticate(String username, String password) {
        String normalized = username == null ? "" : username.strip().toLowerCase(Locale.ROOT);
        Optional<AdministratorAccount> found = administrators.findByUsername(normalized);
        boolean matches = passwords.matches(
                password == null ? "" : password,
                found.map(AdministratorAccount::passwordHash).orElse(unknownAdministratorHash));
        if (found.isEmpty() || !matches || !found.get().enabled()) {
            return Optional.empty();
        }
        AdministratorAccount administrator = found.get();
        return Optional.of(new SignedInAdministrator(
                administrator.id(), administrator.tenantId(), administrator.tenantName(), administrator.username()));
    }
}
