package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.jarsolutions.identity.common.infrastructure.out.persistence.ConstraintViolations;
import com.jarsolutions.identity.directory.application.port.out.LoadUserPort;
import com.jarsolutions.identity.directory.application.port.out.SaveUserPort;
import com.jarsolutions.identity.directory.domain.user.User;
import com.jarsolutions.identity.directory.domain.user.UserConflictException;

@Component
@Transactional(readOnly = true)
class UserPersistenceAdapter implements LoadUserPort, SaveUserPort {

    static final String UNIQUE_TENANT_USERNAME = "uq_users_tenant_username";
    static final String UNIQUE_TENANT_EMAIL = "uq_users_tenant_email";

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

    @Override
    public Optional<User> findByTenantIdAndEmail(UUID tenantId, String email) {
        return users.findByTenantIdAndEmail(tenantId, email).map(UserPersistenceAdapter::toDomain);
    }

    @Override
    public List<User> findPageByTenantId(UUID tenantId, int page, int size) {
        return users.findAllByTenantId(tenantId, PageRequest.of(page, size, Sort.by("username"))).stream()
                .map(UserPersistenceAdapter::toDomain)
                .toList();
    }

    @Override
    public long countByTenantId(UUID tenantId) {
        return users.countByTenantId(tenantId);
    }

    @Override
    @Transactional
    public User create(User user) {
        UserEntity entity = new UserEntity(user.tenantId(), user.username(), user.passwordHash());
        entity.setEmail(user.email());
        entity.setEmailVerified(user.emailVerified());
        entity.setEnabled(user.enabled());
        try {
            // Flushed now, so a taken username or email fails here and not at commit
            return toDomain(users.saveAndFlush(entity));
        } catch (DataIntegrityViolationException e) {
            throw conflictOr(e);
        }
    }

    @Override
    @Transactional
    public User update(User user) {
        UserEntity entity = users.findById(user.id())
                .orElseThrow(() -> new IllegalArgumentException("No user " + user.id()));
        entity.setEmail(user.email());
        entity.setEmailVerified(user.emailVerified());
        entity.setPasswordHash(user.passwordHash());
        entity.setEnabled(user.enabled());
        try {
            users.flush();
            return toDomain(entity);
        } catch (DataIntegrityViolationException e) {
            throw conflictOr(e);
        }
    }

    private static RuntimeException conflictOr(DataIntegrityViolationException e) {
        boolean usernameTaken = ConstraintViolations.violates(e, UNIQUE_TENANT_USERNAME);
        boolean emailTaken = ConstraintViolations.violates(e, UNIQUE_TENANT_EMAIL);
        if (usernameTaken || emailTaken) {
            return new UserConflictException(usernameTaken, emailTaken);
        }
        return e;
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
