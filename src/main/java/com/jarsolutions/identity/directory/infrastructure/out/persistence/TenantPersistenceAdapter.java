package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.jarsolutions.identity.common.infrastructure.out.persistence.ConstraintViolations;
import com.jarsolutions.identity.directory.application.port.out.LoadTenantPort;
import com.jarsolutions.identity.directory.application.port.out.SaveTenantPort;
import com.jarsolutions.identity.directory.domain.tenant.Tenant;
import com.jarsolutions.identity.directory.domain.tenant.TenantNameTakenException;

@Component
class TenantPersistenceAdapter implements LoadTenantPort, SaveTenantPort {

    static final String UNIQUE_NAME = "uq_tenants_name";

    private final TenantJpaRepository tenants;

    TenantPersistenceAdapter(TenantJpaRepository tenants) {
        this.tenants = tenants;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Tenant> findById(UUID id) {
        return tenants.findById(id).map(TenantPersistenceAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByName(String name) {
        return tenants.findByName(name).isPresent();
    }

    @Override
    @Transactional
    public Tenant create(String name) {
        try {
            // Flushed now, so a duplicate name fails here and not at commit
            return toDomain(tenants.saveAndFlush(new TenantEntity(name)));
        } catch (DataIntegrityViolationException e) {
            if (ConstraintViolations.violates(e, UNIQUE_NAME)) {
                throw new TenantNameTakenException(name);
            }
            throw e;
        }
    }

    private static Tenant toDomain(TenantEntity entity) {
        return new Tenant(entity.getId(), entity.getName());
    }
}
