package com.jarsolutions.identity.administrator.infrastructure.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import com.jarsolutions.identity.common.infrastructure.out.persistence.PersistenceFixtures;
import com.jarsolutions.identity.common.infrastructure.out.persistence.PersistenceTest;
import com.jarsolutions.identity.tenant.infrastructure.out.persistence.TenantEntity;

@PersistenceTest
class TenantAdministratorJpaRepositoryTest {

    @Autowired
    private TenantAdministratorJpaRepository administrators;

    @Autowired
    private PersistenceFixtures fixtures;

    @Test
    void findsByUsername() {
        TenantEntity tenant = fixtures.tenant();
        administrators.saveAndFlush(new TenantAdministratorEntity(tenant.getId(), "root", "root@x.io", "h"));

        TenantAdministratorEntity found = administrators.findByUsername("root").orElseThrow();

        assertThat(found.getTenantId()).isEqualTo(tenant.getId());
        assertThat(found.isEnabled()).isTrue();
    }

    @Test
    void rejectsSameUsernameInAnotherTenant() {
        administrators.saveAndFlush(new TenantAdministratorEntity(fixtures.tenant().getId(), "root", "a@x.io", "h"));

        assertThatThrownBy(() -> administrators.saveAndFlush(
                new TenantAdministratorEntity(fixtures.tenant().getId(), "root", "b@x.io", "h")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
