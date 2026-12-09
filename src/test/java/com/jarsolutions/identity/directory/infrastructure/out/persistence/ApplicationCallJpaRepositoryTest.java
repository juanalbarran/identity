package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import com.jarsolutions.identity.common.infrastructure.out.persistence.PersistenceFixtures;
import com.jarsolutions.identity.common.infrastructure.out.persistence.PersistenceTest;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.TenantEntity;

@PersistenceTest
class ApplicationCallJpaRepositoryTest {

    @Autowired
    private ApplicationCallJpaRepository calls;

    @Autowired
    private PersistenceFixtures fixtures;

    @Test
    void allowsCallWithinTenant() {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity fitness = fixtures.application(tenant, "fitness");
        ApplicationEntity finance = fixtures.application(tenant, "finance");

        calls.saveAndFlush(new ApplicationCallEntity(tenant.getId(), fitness.getId(), finance.getId()));

        assertThat(calls.existsById(new ApplicationCallId(fitness.getId(), finance.getId()))).isTrue();
        assertThat(calls.existsById(new ApplicationCallId(finance.getId(), fitness.getId()))).isFalse();
        assertThat(calls.findAllByIdCallerApplicationId(fitness.getId()))
                .extracting(call -> call.getId().targetApplicationId())
                .containsExactly(finance.getId());
    }

    @Test
    void rejectsCallToAnotherTenantsApplication() {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity fitness = fixtures.application(tenant, "fitness");
        ApplicationEntity foreign = fixtures.application(fixtures.tenant(), "foreign");

        assertThatThrownBy(() -> calls.saveAndFlush(
                new ApplicationCallEntity(tenant.getId(), fitness.getId(), foreign.getId())))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rejectsApplicationCallingItself() {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity fitness = fixtures.application(tenant, "fitness");

        assertThatThrownBy(() -> calls.saveAndFlush(
                new ApplicationCallEntity(tenant.getId(), fitness.getId(), fitness.getId())))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
