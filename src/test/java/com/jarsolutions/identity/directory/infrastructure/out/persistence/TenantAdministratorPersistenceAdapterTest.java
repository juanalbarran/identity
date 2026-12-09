package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import com.jarsolutions.identity.common.infrastructure.out.persistence.PersistenceFixtures;
import com.jarsolutions.identity.common.infrastructure.out.persistence.PersistenceTest;
import com.jarsolutions.identity.directory.domain.tenant.AdministratorUsernameTakenException;
import com.jarsolutions.identity.directory.domain.tenant.TenantAdministrator;

@PersistenceTest
@Import(TenantAdministratorPersistenceAdapter.class)
class TenantAdministratorPersistenceAdapterTest {

    @Autowired
    private TenantAdministratorPersistenceAdapter adapter;

    @Autowired
    private PersistenceFixtures fixtures;

    @Test
    void createsAnEnabledAdministrator() {
        String username = "admin-" + UUID.randomUUID();
        UUID tenantId = fixtures.tenant().getId();

        TenantAdministrator administrator = adapter.create(tenantId, username, "a@example.com", "hash");

        assertThat(administrator.enabled()).isTrue();
        assertThat(administrator.tenantId()).isEqualTo(tenantId);
        assertThat(adapter.existsByUsername(username)).isTrue();
        assertThat(adapter.existsByUsername("nobody-" + UUID.randomUUID())).isFalse();
    }

    @Test
    void aDuplicateUsernameViolatingTheConstraintBecomesTheDomainException() {
        String username = "admin-" + UUID.randomUUID();
        adapter.create(fixtures.tenant().getId(), username, "a@example.com", "hash");
        UUID otherTenant = fixtures.tenant().getId();

        assertThatThrownBy(() -> adapter.create(otherTenant, username, "b@example.com", "hash"))
                .isInstanceOf(AdministratorUsernameTakenException.class);
    }
}
