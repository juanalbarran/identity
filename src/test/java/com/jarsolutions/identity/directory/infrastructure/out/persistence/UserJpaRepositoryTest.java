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
class UserJpaRepositoryTest {

    @Autowired
    private UserJpaRepository users;

    @Autowired
    private PersistenceFixtures fixtures;

    @Test
    void sameUsernameInTwoTenantsIsTwoUsers() {
        TenantEntity acme = fixtures.tenant();
        TenantEntity globex = fixtures.tenant();
        UserEntity acmeAlice = fixtures.user(acme, "alice");
        UserEntity globexAlice = fixtures.user(globex, "alice");

        assertThat(acmeAlice.getId()).isNotEqualTo(globexAlice.getId());
        assertThat(users.findByTenantIdAndUsername(acme.getId(), "alice")).contains(acmeAlice);
        assertThat(users.findByTenantIdAndUsername(globex.getId(), "alice")).contains(globexAlice);
    }

    @Test
    void findsByEmailAndTenant() {
        TenantEntity tenant = fixtures.tenant();
        UserEntity alice = new UserEntity(tenant.getId(), "alice", "h");
        alice.setEmail("alice@example.com");
        users.saveAndFlush(alice);
        fixtures.user(tenant, "bob");

        assertThat(users.findByTenantIdAndEmail(tenant.getId(), "alice@example.com")).contains(alice);
        assertThat(users.findAllByTenantId(tenant.getId()))
                .extracting(UserEntity::getUsername)
                .containsExactlyInAnyOrder("alice", "bob");
    }

    @Test
    void newUserIsEnabledAndUnverified() {
        UserEntity user = fixtures.user(fixtures.tenant(), "alice");

        assertThat(user.isEnabled()).isTrue();
        assertThat(user.isEmailVerified()).isFalse();
        assertThat(user.getCreatedAt()).isNotNull();
    }

    @Test
    void rejectsDuplicateUsernameInTenant() {
        TenantEntity tenant = fixtures.tenant();
        fixtures.user(tenant, "alice");

        assertThatThrownBy(() -> users.saveAndFlush(new UserEntity(tenant.getId(), "alice", "h")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void usersWithoutEmailDoNotClash() {
        TenantEntity tenant = fixtures.tenant();
        fixtures.user(tenant, "alice");
        fixtures.user(tenant, "bob");

        assertThat(users.findAllByTenantId(tenant.getId())).hasSize(2);
    }
}
