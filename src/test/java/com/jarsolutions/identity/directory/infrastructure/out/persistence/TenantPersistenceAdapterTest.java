package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import com.jarsolutions.identity.common.infrastructure.out.persistence.PersistenceTest;
import com.jarsolutions.identity.directory.domain.tenant.Tenant;
import com.jarsolutions.identity.directory.domain.tenant.TenantNameTakenException;

@PersistenceTest
@Import(TenantPersistenceAdapter.class)
class TenantPersistenceAdapterTest {

    @Autowired
    private TenantPersistenceAdapter adapter;

    @Test
    void createsAndFindsATenant() {
        String name = "tenant-" + UUID.randomUUID();

        Tenant tenant = adapter.create(name);

        assertThat(tenant.id()).isNotNull();
        assertThat(adapter.existsByName(name)).isTrue();
        assertThat(adapter.findById(tenant.id())).contains(tenant);
    }

    @Test
    void aDuplicateNameViolatingTheConstraintBecomesTheDomainException() {
        String name = "tenant-" + UUID.randomUUID();
        adapter.create(name);

        assertThatThrownBy(() -> adapter.create(name)).isInstanceOf(TenantNameTakenException.class);
    }
}
