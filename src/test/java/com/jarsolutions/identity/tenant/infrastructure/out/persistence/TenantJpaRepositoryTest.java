package com.jarsolutions.identity.tenant.infrastructure.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

import com.jarsolutions.identity.access.infrastructure.out.persistence.RoleEntity;
import com.jarsolutions.identity.access.infrastructure.out.persistence.UserApplicationAccessEntity;
import com.jarsolutions.identity.access.infrastructure.out.persistence.UserRoleEntity;
import com.jarsolutions.identity.administrator.infrastructure.out.persistence.TenantAdministratorEntity;
import com.jarsolutions.identity.application.infrastructure.out.persistence.ApplicationCallEntity;
import com.jarsolutions.identity.application.infrastructure.out.persistence.ApplicationEntity;
import com.jarsolutions.identity.common.infrastructure.out.persistence.PersistenceFixtures;
import com.jarsolutions.identity.common.infrastructure.out.persistence.PersistenceTest;
import com.jarsolutions.identity.user.infrastructure.out.persistence.UserEntity;

@PersistenceTest
class TenantJpaRepositoryTest {

    @Autowired
    private TenantJpaRepository tenants;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private PersistenceFixtures fixtures;

    @Test
    void savesAndFindsByName() {
        TenantEntity saved = tenants.saveAndFlush(new TenantEntity("acme"));
        entityManager.clear();

        TenantEntity found = tenants.findByName("acme").orElseThrow();

        assertThat(found).isEqualTo(saved);
        assertThat(found.getId()).isNotNull();
        assertThat(found.getCreatedAt()).isNotNull();
        assertThat(found.getUpdatedAt()).isNotNull();
    }

    @Test
    void rejectsDuplicateName() {
        tenants.saveAndFlush(new TenantEntity("acme"));

        assertThatThrownBy(() -> tenants.saveAndFlush(new TenantEntity("acme")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void deletingTenantDeletesEverythingItOwns() {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity fitness = fixtures.application(tenant, "fitness");
        ApplicationEntity finance = fixtures.application(tenant, "finance");
        UserEntity alice = fixtures.user(tenant, "alice");
        fixtures.access(alice, fitness);
        RoleEntity member = fixtures.role(fitness, "member");
        entityManager.persist(new UserRoleEntity(fitness.getId(), alice.getId(), member.getId()));
        entityManager.persist(new ApplicationCallEntity(tenant.getId(), fitness.getId(), finance.getId()));
        entityManager.persist(new TenantAdministratorEntity(tenant.getId(), "admin-" + tenant.getId(), "a@x.io", "h"));
        entityManager.flush();
        entityManager.clear();

        tenants.deleteById(tenant.getId());
        tenants.flush();
        entityManager.clear();

        for (Class<?> owned : new Class<?>[] {ApplicationEntity.class, UserEntity.class,
                UserApplicationAccessEntity.class, RoleEntity.class, UserRoleEntity.class,
                ApplicationCallEntity.class, TenantAdministratorEntity.class}) {
            Long remaining = entityManager.getEntityManager()
                    .createQuery("select count(e) from " + owned.getSimpleName() + " e", Long.class)
                    .getSingleResult();
            assertThat(remaining).as(owned.getSimpleName()).isZero();
        }
    }
}
