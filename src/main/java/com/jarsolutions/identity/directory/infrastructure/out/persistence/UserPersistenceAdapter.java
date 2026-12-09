package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.jarsolutions.identity.directory.application.port.out.LoadUserPort;
import com.jarsolutions.identity.directory.domain.user.User;

@Component
@Transactional(readOnly = true)
class UserPersistenceAdapter implements LoadUserPort {

    private final UserJpaRepository users;

    UserPersistenceAdapter(UserJpaRepository users) {
        this.users = users;
    }

    @Override
    public Optional<User> findById(UUID id) {
        return users.findById(id).map(UserPersistenceAdapter::toDomain);
    }

    @Override
    public Optional<User> findByTenantIdAndUsername(UUID tenantId, String username) {
        return users.findByTenantIdAndUsername(tenantId, username).map(UserPersistenceAdapter::toDomain);
    }

    private static User toDomain(UserEntity entity) {
        return new User(
                entity.getId(),
                entity.getTenantId(),
                entity.getUsername(),
                entity.getEmail(),
                entity.isEmailVerified(),
                entity.getPasswordHash(),
                entity.isEnabled());
    }
}
