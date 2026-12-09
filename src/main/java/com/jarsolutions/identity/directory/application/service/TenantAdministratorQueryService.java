package com.jarsolutions.identity.directory.application.service;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jarsolutions.identity.directory.application.port.in.AdministratorView;
import com.jarsolutions.identity.directory.application.port.in.TenantAdministratorQuery;
import com.jarsolutions.identity.directory.application.port.out.LoadTenantAdministratorPort;
import com.jarsolutions.identity.directory.application.port.out.LoadTenantPort;
import com.jarsolutions.identity.directory.domain.tenant.Tenant;
import com.jarsolutions.identity.directory.domain.tenant.TenantAdministrator;

@Service
@Transactional(readOnly = true)
class TenantAdministratorQueryService implements TenantAdministratorQuery {

    private final LoadTenantAdministratorPort administrators;
    private final LoadTenantPort tenants;

    TenantAdministratorQueryService(LoadTenantAdministratorPort administrators, LoadTenantPort tenants) {
        this.administrators = administrators;
        this.tenants = tenants;
    }

    @Override
    public Optional<AdministratorView> findByUsername(String username) {
        return administrators.findByUsername(username).map(this::view);
    }

    /** Every administrator belongs to a tenant: the foreign key guarantees it. */
    private AdministratorView view(TenantAdministrator administrator) {
        Tenant tenant = tenants.findById(administrator.tenantId()).orElseThrow();
        return new AdministratorView(
                administrator.id(),
                tenant.id(),
                tenant.name(),
                administrator.username(),
                administrator.passwordHash(),
                administrator.enabled());
    }
}
