package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.jarsolutions.identity.directory.application.port.out.LoadAccessPort;
import com.jarsolutions.identity.directory.application.port.out.SaveAccessPort;

@Component
@Transactional(readOnly = true)
class AccessPersistenceAdapter implements LoadAccessPort, SaveAccessPort {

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

    @Override
    public Set<UUID> grantedApplicationIds(UUID userId) {
        return access.findAllByIdUserId(userId).stream()
                .map(grant -> grant.getId().applicationId())
                .collect(Collectors.toSet());
    }

    @Override
    @Transactional
    public void grant(UUID tenantId, UUID userId, UUID applicationId) {
        if (!hasAccess(userId, applicationId)) {
            access.saveAndFlush(new UserApplicationAccessEntity(tenantId, userId, applicationId));
        }
    }

    @Override
    @Transactional
    public void revoke(UUID userId, UUID applicationId) {
        // The database removes the user's roles in the application with it
        access.deleteById(new UserApplicationAccessId(userId, applicationId));
        access.flush();
    }
}
