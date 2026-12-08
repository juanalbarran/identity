package com.jarsolutions.identity.administrator.infrastructure.out.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.jarsolutions.identity.administrator.application.port.out.LoadTenantAdministratorPort;
import com.jarsolutions.identity.administrator.application.port.out.SaveTenantAdministratorPort;
import com.jarsolutions.identity.administrator.domain.AdministratorUsernameTakenException;
import com.jarsolutions.identity.administrator.domain.TenantAdministrator;
import com.jarsolutions.identity.common.infrastructure.out.persistence.ConstraintViolations;

@Component
class TenantAdministratorPersistenceAdapter implements LoadTenantAdministratorPort, SaveTenantAdministratorPort {

    static final String UNIQUE_USERNAME = "uq_tenant_administrators_username";

    private final TenantAdministratorJpaRepository administrators;

    TenantAdministratorPersistenceAdapter(TenantAdministratorJpaRepository administrators) {
        this.administrators = administrators;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TenantAdministrator> findByUsername(String username) {
        return administrators.findByUsername(username).map(TenantAdministratorPersistenceAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByUsername(String username) {
        return administrators.findByUsername(username).isPresent();
    }

    @Override
    @Transactional
    public TenantAdministrator create(UUID tenantId, String username, String email, String passwordHash) {
        try {
            // Flushed now, so a duplicate username fails here and not at commit
            return toDomain(administrators.saveAndFlush(
                    new TenantAdministratorEntity(tenantId, username, email, passwordHash)));
        } catch (DataIntegrityViolationException e) {
            if (ConstraintViolations.violates(e, UNIQUE_USERNAME)) {
                throw new AdministratorUsernameTakenException(username);
            }
            throw e;
        }
    }

    static TenantAdministrator toDomain(TenantAdministratorEntity entity) {
        return new TenantAdministrator(
                entity.getId(),
                entity.getTenantId(),
                entity.getUsername(),
                entity.getEmail(),
                entity.getPasswordHash(),
                entity.isEnabled());
    }
}
