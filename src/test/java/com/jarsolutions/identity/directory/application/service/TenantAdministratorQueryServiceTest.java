package com.jarsolutions.identity.directory.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.jarsolutions.identity.directory.application.port.in.AdministratorView;
import com.jarsolutions.identity.directory.application.port.out.LoadTenantAdministratorPort;
import com.jarsolutions.identity.directory.application.port.out.LoadTenantPort;
import com.jarsolutions.identity.directory.domain.tenant.Tenant;
import com.jarsolutions.identity.directory.domain.tenant.TenantAdministrator;

class TenantAdministratorQueryServiceTest {

    private static final Tenant TENANT = new Tenant(UUID.randomUUID(), "Demo");
    private static final TenantAdministrator ADMIN = new TenantAdministrator(
            UUID.randomUUID(), TENANT.id(), "admin", "admin@example.com", "{bcrypt}hash", true);

    private final TenantAdministratorQueryService service = new TenantAdministratorQueryService(
            new LoadTenantAdministratorPort() {
                @Override
                public Optional<TenantAdministrator> findByUsername(String username) {
                    return Optional.of(ADMIN).filter(admin -> admin.username().equals(username));
                }

                @Override
                public boolean existsByUsername(String username) {
                    return ADMIN.username().equals(username);
                }
            },
            new LoadTenantPort() {
                @Override
                public Optional<Tenant> findById(UUID id) {
                    return Optional.of(TENANT).filter(tenant -> tenant.id().equals(id));
                }

                @Override
                public boolean existsByName(String name) {
                    return TENANT.name().equals(name);
                }
            });

    @Test
    void anAdministratorBecomesAViewWithTheirTenantName() {
        assertThat(service.findByUsername("admin")).contains(new AdministratorView(
                ADMIN.id(), TENANT.id(), "Demo", "admin", "{bcrypt}hash", true));
    }

    @Test
    void anUnknownAdministratorIsEmpty() {
        assertThat(service.findByUsername("nobody")).isEmpty();
    }
}
