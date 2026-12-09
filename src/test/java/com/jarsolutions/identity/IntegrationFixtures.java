package com.jarsolutions.identity;

import java.util.UUID;

import jakarta.persistence.EntityManager;

import org.springframework.boot.test.context.TestComponent;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

import com.jarsolutions.identity.directory.infrastructure.out.persistence.PermissionEntity;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.RoleEntity;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.RolePermissionEntity;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.UserApplicationAccessEntity;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.UserRoleEntity;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.TenantAdministratorEntity;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.ApplicationEntity;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.ClientType;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.Protocol;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.RedirectUri;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.RedirectUriType;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.TenantEntity;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.UserEntity;

/**
 * Creates committed data for integration tests. Names are unique, so tests do not
 * clean up and do not interfere with each other.
 */
@TestComponent
public class IntegrationFixtures {

    public static final String REDIRECT_URI = "http://127.0.0.1:3000/callback";

    private final EntityManager entityManager;
    private final TransactionTemplate transactions;
    private final PasswordEncoder passwordEncoder;

    public IntegrationFixtures(
            EntityManager entityManager, TransactionTemplate transactions, PasswordEncoder passwordEncoder) {
        this.entityManager = entityManager;
        this.transactions = transactions;
        this.passwordEncoder = passwordEncoder;
    }

    public TenantEntity tenant() {
        return persist(new TenantEntity("tenant-" + UUID.randomUUID()));
    }

    /** A public OpenID Connect (OIDC) application, as a browser application would be. */
    public ApplicationEntity publicApplication(TenantEntity tenant, boolean ssoEnabled) {
        ApplicationEntity application = new ApplicationEntity(
                tenant.getId(), "App " + UUID.randomUUID(), "client-" + UUID.randomUUID(),
                ClientType.PUBLIC, Protocol.OIDC);
        application.setSsoEnabled(ssoEnabled);
        application.getRedirectUris().add(new RedirectUri(RedirectUriType.REDIRECT, REDIRECT_URI));
        return persist(application);
    }

    /** A confidential OpenID Connect (OIDC) application with the given secret. */
    public ApplicationEntity confidentialApplication(TenantEntity tenant, String secret) {
        ApplicationEntity application = new ApplicationEntity(
                tenant.getId(), "App " + UUID.randomUUID(), "client-" + UUID.randomUUID(),
                ClientType.CONFIDENTIAL, Protocol.OIDC);
        application.setClientSecretHash(passwordEncoder.encode(secret));
        application.setSsoEnabled(true);
        application.getRedirectUris().add(new RedirectUri(RedirectUriType.REDIRECT, REDIRECT_URI));
        return persist(application);
    }

    public UserEntity user(TenantEntity tenant, String username, String password) {
        UserEntity user = new UserEntity(tenant.getId(), username, passwordEncoder.encode(password));
        user.setEmail(username + "@example.com");
        user.setEmailVerified(true);
        return persist(user);
    }

    public void grantAccess(UserEntity user, ApplicationEntity application) {
        persist(new UserApplicationAccessEntity(user.getTenantId(), user.getId(), application.getId()));
    }

    /** A role holding the given permissions, assigned to the user. */
    public void assignRole(UserEntity user, ApplicationEntity application, String... permissionNames) {
        RoleEntity role = persist(new RoleEntity(application.getId(), "role-" + UUID.randomUUID()));
        for (String name : permissionNames) {
            PermissionEntity permission = persist(new PermissionEntity(application.getId(), name));
            persist(new RolePermissionEntity(application.getId(), role.getId(), permission.getId()));
        }
        persist(new UserRoleEntity(application.getId(), user.getId(), role.getId()));
    }

    public void disable(UserEntity user) {
        transactions.executeWithoutResult(status -> entityManager.find(UserEntity.class, user.getId()).setEnabled(false));
    }

    public TenantAdministratorEntity administrator(TenantEntity tenant, String password) {
        String username = "admin-" + UUID.randomUUID();
        return persist(new TenantAdministratorEntity(
                tenant.getId(), username, username + "@example.com", passwordEncoder.encode(password)));
    }

    private <T> T persist(T entity) {
        return transactions.execute(status -> {
            entityManager.persist(entity);
            return entity;
        });
    }
}
