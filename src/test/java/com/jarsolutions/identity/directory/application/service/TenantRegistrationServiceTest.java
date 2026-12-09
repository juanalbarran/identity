package com.jarsolutions.identity.directory.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

import org.junit.jupiter.api.Test;

import com.jarsolutions.identity.common.application.port.out.PasswordHasher;
import com.jarsolutions.identity.directory.application.port.in.RegisterTenantCommand;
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

/** The registration rules, with the ports replaced by in-memory stubs. */
class TenantRegistrationServiceTest {

    private static final String PASSWORD = "a long enough password";

    private final Map<String, Tenant> tenants = new HashMap<>();
    private final Map<String, TenantAdministrator> administrators = new HashMap<>();
    /** Simulates a registration that commits between the check and the insert. */
    private boolean raceOnTenant;
    private boolean raceOnUsername;

    private final TenantRegistrationService service = new TenantRegistrationService(
            new LoadTenantPort() {
                @Override
                public Optional<Tenant> findById(UUID id) {
                    return tenants.values().stream().filter(t -> t.id().equals(id)).findFirst();
                }

                @Override
                public boolean existsByName(String name) {
                    return tenants.containsKey(name);
                }
            },
            (SaveTenantPort) name -> {
                if (raceOnTenant || tenants.containsKey(name)) {
                    throw new TenantNameTakenException(name);
                }
                Tenant tenant = new Tenant(UUID.randomUUID(), name);
                tenants.put(name, tenant);
                return tenant;
            },
            new LoadTenantAdministratorPort() {
                @Override
                public Optional<TenantAdministrator> findByUsername(String username) {
                    return Optional.ofNullable(administrators.get(username));
                }

                @Override
                public boolean existsByUsername(String username) {
                    return administrators.containsKey(username);
                }
            },
            (SaveTenantAdministratorPort) (tenantId, username, email, hash) -> {
                if (raceOnUsername || administrators.containsKey(username)) {
                    throw new AdministratorUsernameTakenException(username);
                }
                TenantAdministrator administrator =
                        new TenantAdministrator(UUID.randomUUID(), tenantId, username, email, hash, true);
                administrators.put(username, administrator);
                return administrator;
            },
            new PasswordHasher() {
                @Override
                public String hash(String rawPassword) {
                    return "hash:" + rawPassword;
                }

                @Override
                public boolean matches(String rawPassword, String hash) {
                    return hash.equals("hash:" + rawPassword);
                }
            });

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void registersATenantAndItsFirstAdministrator() {
        RegisteredAdministrator registered = service.register(
                new RegisterTenantCommand("  Acme Corp ", " Ana.Admin ", "Ana@Example.COM", PASSWORD));

        assertThat(registered.tenantName()).isEqualTo("Acme Corp");
        assertThat(registered.username()).isEqualTo("ana.admin");
        TenantAdministrator stored = administrators.get("ana.admin");
        assertThat(stored.tenantId()).isEqualTo(tenants.get("Acme Corp").id());
        assertThat(stored.email()).isEqualTo("ana@example.com");
        assertThat(stored.passwordHash()).isEqualTo("hash:" + PASSWORD);
        assertThat(stored.enabled()).isTrue();
    }

    @Test
    void reportsBothConflictsAtOnce() {
        service.register(new RegisterTenantCommand("Acme", "ana", "ana@example.com", PASSWORD));

        assertThatThrownBy(() -> service.register(new RegisterTenantCommand("Acme", "ana", "x@example.com", PASSWORD)))
                .isInstanceOfSatisfying(RegistrationConflictException.class, e -> {
                    assertThat(e.tenantNameTaken()).isTrue();
                    assertThat(e.usernameTaken()).isTrue();
                });
        assertThatThrownBy(() -> service.register(new RegisterTenantCommand("Other", "ana", "x@example.com", PASSWORD)))
                .isInstanceOfSatisfying(RegistrationConflictException.class, e -> {
                    assertThat(e.tenantNameTaken()).isFalse();
                    assertThat(e.usernameTaken()).isTrue();
                });
    }

    @Test
    void aRaceLostAtInsertIsStillAConflict() {
        raceOnTenant = true;
        assertThatThrownBy(() -> service.register(new RegisterTenantCommand("Acme", "ana", "a@example.com", PASSWORD)))
                .isInstanceOfSatisfying(RegistrationConflictException.class, e ->
                        assertThat(e.tenantNameTaken()).isTrue());

        raceOnTenant = false;
        raceOnUsername = true;
        assertThatThrownBy(() -> service.register(new RegisterTenantCommand("Acme", "ana", "a@example.com", PASSWORD)))
                .isInstanceOfSatisfying(RegistrationConflictException.class, e ->
                        assertThat(e.usernameTaken()).isTrue());
    }

    @Test
    void validationRules() {
        assertThat(violations(new RegisterTenantCommand("Acme", "ana", "ana@example.com", PASSWORD))).isEmpty();
        assertThat(violations(new RegisterTenantCommand(" ab ", "ana", "ana@example.com", PASSWORD)))
                .containsExactly("tenantName");
        assertThat(violations(new RegisterTenantCommand("Acme", "ana smith", "ana@example.com", PASSWORD)))
                .containsExactly("username");
        assertThat(violations(new RegisterTenantCommand("Acme", "ana", "not an email", PASSWORD)))
                .containsExactly("email");
        assertThat(violations(new RegisterTenantCommand("Acme", "ana", "ana@example.com", "short")))
                .containsExactly("passwordLengthValid");
        // 24 three-byte characters: 72 bytes is the limit, 25 of them is too long
        assertThat(violations(new RegisterTenantCommand("Acme", "ana", "ana@example.com", "€".repeat(24)))).isEmpty();
        assertThat(violations(new RegisterTenantCommand("Acme", "ana", "ana@example.com", "€".repeat(25))))
                .containsExactly("passwordLengthValid");
    }

    @Test
    void theCommandNeverPrintsThePassword() {
        assertThat(new RegisterTenantCommand("Acme", "ana", "ana@example.com", PASSWORD).toString())
                .doesNotContain(PASSWORD);
    }

    private Set<String> violations(RegisterTenantCommand command) {
        return validator.validate(command).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }
}
