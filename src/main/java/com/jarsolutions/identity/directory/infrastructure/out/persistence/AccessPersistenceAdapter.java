package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.jarsolutions.identity.directory.application.port.out.LoadAccessPort;

@Component
@Transactional(readOnly = true)
class AccessPersistenceAdapter implements LoadAccessPort {

    private final UserApplicationAccessJpaRepository access;
    private final PermissionJpaRepository permissions;

    AccessPersistenceAdapter(UserApplicationAccessJpaRepository access, PermissionJpaRepository permissions) {
        this.access = access;
        this.permissions = permissions;
    }

    @Override
    public boolean hasAccess(UUID userId, UUID applicationId) {
        return access.existsById(new UserApplicationAccessId(userId, applicationId));
    }

    @Override
    public Set<String> permissionNames(UUID userId, UUID applicationId) {
        return permissions.findPermissionNamesByUserIdAndApplicationId(userId, applicationId);
    }
}
