package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

import com.jarsolutions.identity.directory.infrastructure.out.persistence.ApplicationEntity;
import com.jarsolutions.identity.common.infrastructure.out.persistence.PersistenceFixtures;
import com.jarsolutions.identity.common.infrastructure.out.persistence.PersistenceTest;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.TenantEntity;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.UserEntity;

@PersistenceTest
class AccessJpaRepositoriesTest {

    @Autowired
    private UserApplicationAccessJpaRepository access;

    @Autowired
    private RoleJpaRepository roles;

    @Autowired
    private PermissionJpaRepository permissions;

    @Autowired
    private RolePermissionJpaRepository rolePermissions;

    @Autowired
    private UserRoleJpaRepository userRoles;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private PersistenceFixtures fixtures;

    @Test
    void grantsAccessWithinTenant() {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity fitness = fixtures.application(tenant, "fitness");
        UserEntity alice = fixtures.user(tenant, "alice");

        access.saveAndFlush(new UserApplicationAccessEntity(tenant.getId(), alice.getId(), fitness.getId()));

        assertThat(access.existsById(new UserApplicationAccessId(alice.getId(), fitness.getId()))).isTrue();
        assertThat(access.findAllByIdUserId(alice.getId())).hasSize(1);
        assertThat(access.findAllByIdApplicationId(fitness.getId())).hasSize(1);
    }

    @Test
    void rejectsAccessToAnotherTenantsApplication() {
        TenantEntity tenant = fixtures.tenant();
        UserEntity alice = fixtures.user(tenant, "alice");
        ApplicationEntity foreign = fixtures.application(fixtures.tenant(), "foreign");

        assertThatThrownBy(() -> access.saveAndFlush(
                new UserApplicationAccessEntity(tenant.getId(), alice.getId(), foreign.getId())))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void findsRolesAndPermissionsByApplication() {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity fitness = fixtures.application(tenant, "fitness");
        ApplicationEntity finance = fixtures.application(tenant, "finance");
        RoleEntity member = fixtures.role(fitness, "member");
        fixtures.role(finance, "member");
        PermissionEntity write = fixtures.permission(fitness, "workouts:write");
        rolePermissions.saveAndFlush(new RolePermissionEntity(fitness.getId(), member.getId(), write.getId()));

        assertThat(roles.findAllByApplicationId(fitness.getId())).containsExactly(member);
        assertThat(roles.findByApplicationIdAndName(fitness.getId(), "member")).contains(member);
        assertThat(permissions.findAllByApplicationId(fitness.getId())).containsExactly(write);
        assertThat(permissions.findByApplicationIdAndName(fitness.getId(), "workouts:write")).contains(write);
        assertThat(rolePermissions.findAllByIdRoleId(member.getId()))
                .extracting(link -> link.getId().permissionId())
                .containsExactly(write.getId());
    }

    @Test
    void rejectsDuplicateRoleNameInApplication() {
        ApplicationEntity fitness = fixtures.application(fixtures.tenant(), "fitness");
        fixtures.role(fitness, "member");

        assertThatThrownBy(() -> roles.saveAndFlush(new RoleEntity(fitness.getId(), "member")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void returnsPermissionNamesThroughRoles() {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity fitness = fixtures.application(tenant, "fitness");
        UserEntity alice = fixtures.user(tenant, "alice");
        fixtures.access(alice, fitness);
        RoleEntity member = fixtures.role(fitness, "member");
        RoleEntity coach = fixtures.role(fitness, "coach");
        PermissionEntity read = fixtures.permission(fitness, "workouts:read");
        PermissionEntity write = fixtures.permission(fitness, "workouts:write");
        fixtures.permission(fitness, "plans:publish");
        rolePermissions.saveAll(List.of(
                new RolePermissionEntity(fitness.getId(), member.getId(), read.getId()),
                new RolePermissionEntity(fitness.getId(), coach.getId(), read.getId()),
                new RolePermissionEntity(fitness.getId(), coach.getId(), write.getId())));
        userRoles.saveAll(List.of(
                new UserRoleEntity(fitness.getId(), alice.getId(), member.getId()),
                new UserRoleEntity(fitness.getId(), alice.getId(), coach.getId())));
        entityManager.flush();

        assertThat(permissions.findPermissionNamesByUserIdAndApplicationId(alice.getId(), fitness.getId()))
                .containsExactlyInAnyOrder("workouts:read", "workouts:write");
        assertThat(userRoles.findAllByIdUserIdAndApplicationId(alice.getId(), fitness.getId())).hasSize(2);
    }

    @Test
    void rejectsRoleWithoutApplicationAccess() {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity fitness = fixtures.application(tenant, "fitness");
        UserEntity bob = fixtures.user(tenant, "bob");
        RoleEntity member = fixtures.role(fitness, "member");

        assertThatThrownBy(() -> userRoles.saveAndFlush(
                new UserRoleEntity(fitness.getId(), bob.getId(), member.getId())))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rejectsRoleOfAnotherApplication() {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity fitness = fixtures.application(tenant, "fitness");
        ApplicationEntity finance = fixtures.application(tenant, "finance");
        UserEntity alice = fixtures.user(tenant, "alice");
        fixtures.access(alice, fitness);
        RoleEntity financeRole = fixtures.role(finance, "member");

        assertThatThrownBy(() -> userRoles.saveAndFlush(
                new UserRoleEntity(fitness.getId(), alice.getId(), financeRole.getId())))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rejectsPermissionOfAnotherApplicationInRole() {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity fitness = fixtures.application(tenant, "fitness");
        ApplicationEntity finance = fixtures.application(tenant, "finance");
        RoleEntity member = fixtures.role(fitness, "member");
        PermissionEntity budget = fixtures.permission(finance, "budget:read");

        assertThatThrownBy(() -> rolePermissions.saveAndFlush(
                new RolePermissionEntity(fitness.getId(), member.getId(), budget.getId())))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void revokingAccessRemovesRoles() {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity fitness = fixtures.application(tenant, "fitness");
        UserEntity alice = fixtures.user(tenant, "alice");
        fixtures.access(alice, fitness);
        RoleEntity member = fixtures.role(fitness, "member");
        userRoles.saveAndFlush(new UserRoleEntity(fitness.getId(), alice.getId(), member.getId()));
        entityManager.clear();

        access.deleteById(new UserApplicationAccessId(alice.getId(), fitness.getId()));
        access.flush();
        entityManager.clear();

        assertThat(userRoles.findAllByIdUserIdAndApplicationId(alice.getId(), fitness.getId())).isEmpty();
    }
}
