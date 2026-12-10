package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

import com.jarsolutions.identity.common.infrastructure.out.persistence.PersistenceFixtures;
import com.jarsolutions.identity.common.infrastructure.out.persistence.PersistenceTest;

@PersistenceTest
@Import(AccessPersistenceAdapter.class)
class AccessPersistenceAdapterTest {

    @Autowired
    private AccessPersistenceAdapter adapter;

    @Autowired
    private PersistenceFixtures fixtures;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void grantingIsIdempotentAndListsTheGrantedApplications() {
        TenantEntity tenant = fixtures.tenant();
        UserEntity user = fixtures.user(tenant, "alice");
        ApplicationEntity first = fixtures.application(tenant, "First");
        fixtures.application(tenant, "Second");

        adapter.grant(tenant.getId(), user.getId(), first.getId());
        adapter.grant(tenant.getId(), user.getId(), first.getId());

        assertThat(adapter.grantedApplicationIds(user.getId())).containsExactly(first.getId());
        assertThat(adapter.hasAccess(user.getId(), first.getId())).isTrue();
    }

    @Test
    void revokingRemovesTheUsersRolesInTheApplication() {
        TenantEntity tenant = fixtures.tenant();
        UserEntity user = fixtures.user(tenant, "alice");
        ApplicationEntity application = fixtures.application(tenant, "App");
        adapter.grant(tenant.getId(), user.getId(), application.getId());
        RoleEntity role = fixtures.role(application, "reader");
        PermissionEntity permission = fixtures.permission(application, "notes:read");
        entityManager.persist(new RolePermissionEntity(application.getId(), role.getId(), permission.getId()));
        entityManager.persist(new UserRoleEntity(application.getId(), user.getId(), role.getId()));
        entityManager.flush();
        assertThat(adapter.permissionNames(user.getId(), application.getId())).containsExactly("notes:read");

        adapter.revoke(user.getId(), application.getId());
        entityManager.clear();

        assertThat(adapter.hasAccess(user.getId(), application.getId())).isFalse();
        assertThat(adapter.permissionNames(user.getId(), application.getId())).isEmpty();
        assertThat(entityManager.getEntityManager()
                .createQuery("select count(r) from UserRoleEntity r where r.id.userId = :user", Long.class)
                .setParameter("user", user.getId())
                .getSingleResult())
                .as("no user role left behind").isZero();
    }

    @Test
    void revokingWithoutAGrantChangesNothing() {
        TenantEntity tenant = fixtures.tenant();
        UserEntity user = fixtures.user(tenant, "alice");
        ApplicationEntity application = fixtures.application(tenant, "App");

        adapter.revoke(user.getId(), application.getId());

        assertThat(adapter.grantedApplicationIds(user.getId())).isEmpty();
    }
}
