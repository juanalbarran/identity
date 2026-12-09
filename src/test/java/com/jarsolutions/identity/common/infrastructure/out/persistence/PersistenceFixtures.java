package com.jarsolutions.identity.common.infrastructure.out.persistence;

import java.util.UUID;

import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import com.jarsolutions.identity.directory.infrastructure.out.persistence.PermissionEntity;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.RoleEntity;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.UserApplicationAccessEntity;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.ApplicationEntity;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.ClientType;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.Protocol;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.TenantEntity;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.UserEntity;

/** Creates and flushes the rows most persistence tests need. */
public class PersistenceFixtures {

    private final TestEntityManager entityManager;

    public PersistenceFixtures(TestEntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public TenantEntity tenant() {
        return entityManager.persistFlushFind(new TenantEntity("tenant-" + UUID.randomUUID()));
    }

    /** A confidential OpenID Connect application, with a unique client id. */
    public ApplicationEntity application(TenantEntity tenant, String name) {
        ApplicationEntity application = new ApplicationEntity(
                tenant.getId(), name, "client-" + UUID.randomUUID(), ClientType.CONFIDENTIAL, Protocol.OIDC);
        application.setClientSecretHash("secret-hash");
        return entityManager.persistFlushFind(application);
    }

    public UserEntity user(TenantEntity tenant, String username) {
        return entityManager.persistFlushFind(new UserEntity(tenant.getId(), username, "password-hash"));
    }

    public UserApplicationAccessEntity access(UserEntity user, ApplicationEntity application) {
        return entityManager.persistFlushFind(
                new UserApplicationAccessEntity(user.getTenantId(), user.getId(), application.getId()));
    }

    public RoleEntity role(ApplicationEntity application, String name) {
        return entityManager.persistFlushFind(new RoleEntity(application.getId(), name));
    }

    public PermissionEntity permission(ApplicationEntity application, String name) {
        return entityManager.persistFlushFind(new PermissionEntity(application.getId(), name));
    }
}
