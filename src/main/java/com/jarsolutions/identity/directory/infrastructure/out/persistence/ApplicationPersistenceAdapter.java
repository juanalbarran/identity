package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.jarsolutions.identity.common.infrastructure.out.persistence.ConstraintViolations;
import com.jarsolutions.identity.directory.application.port.out.LoadApplicationPort;
import com.jarsolutions.identity.directory.application.port.out.SaveApplicationPort;
import com.jarsolutions.identity.directory.domain.application.Application;
import com.jarsolutions.identity.directory.domain.application.ApplicationConflictException;

@Component
@Transactional(readOnly = true)
class ApplicationPersistenceAdapter implements LoadApplicationPort, SaveApplicationPort {

    static final String UNIQUE_CLIENT_ID = "uq_applications_client_id";
    static final String UNIQUE_TENANT_NAME = "uq_applications_tenant_name";

    private final ApplicationJpaRepository applications;

    ApplicationPersistenceAdapter(ApplicationJpaRepository applications) {
        this.applications = applications;
    }

    @Override
    public Optional<Application> findById(UUID id) {
        return applications.findById(id).map(ApplicationPersistenceAdapter::toDomain);
    }

    @Override
    public Optional<Application> findByClientId(String clientId) {
        return applications.findByClientId(clientId).map(ApplicationPersistenceAdapter::toDomain);
    }

    @Override
    public Optional<Application> findByTenantIdAndName(UUID tenantId, String name) {
        return applications.findByTenantIdAndName(tenantId, name).map(ApplicationPersistenceAdapter::toDomain);
    }

    @Override
    public List<Application> findAllByTenantId(UUID tenantId) {
        return applications.findAllByTenantIdOrderByNameAsc(tenantId).stream()
                .map(ApplicationPersistenceAdapter::toDomain)
                .toList();
    }

    @Override
    public long countByTenantId(UUID tenantId) {
        return applications.countByTenantId(tenantId);
    }

    @Override
    @Transactional
    public Application create(Application application) {
        ApplicationEntity entity = new ApplicationEntity(application.tenantId(), application.name(),
                application.clientId(), application.clientType(), application.protocol());
        copy(application, entity);
        try {
            // Flushed now, so a taken name or client id fails here and not at commit
            return toDomain(applications.saveAndFlush(entity));
        } catch (DataIntegrityViolationException e) {
            throw conflictOr(e);
        }
    }

    @Override
    @Transactional
    public Application update(Application application) {
        ApplicationEntity entity = applications.findById(application.id())
                .orElseThrow(() -> new IllegalArgumentException("No application " + application.id()));
        entity.setName(application.name());
        entity.setClientType(application.clientType());
        entity.setProtocol(application.protocol());
        copy(application, entity);
        try {
            applications.flush();
            return toDomain(entity);
        } catch (DataIntegrityViolationException e) {
            throw conflictOr(e);
        }
    }

    /** Copies what both create and update set beyond the constructor's arguments. */
    private static void copy(Application application, ApplicationEntity entity) {
        entity.setClientSecretHash(application.clientSecretHash());
        entity.setSsoEnabled(application.ssoEnabled());
        Set<RedirectUri> uris = entity.getRedirectUris();
        uris.clear();
        application.redirectUris().forEach(uri -> uris.add(new RedirectUri(RedirectUriType.REDIRECT, uri)));
        application.postLogoutRedirectUris()
                .forEach(uri -> uris.add(new RedirectUri(RedirectUriType.POST_LOGOUT, uri)));
    }

    private static RuntimeException conflictOr(DataIntegrityViolationException e) {
        boolean nameTaken = ConstraintViolations.violates(e, UNIQUE_TENANT_NAME);
        boolean clientIdTaken = ConstraintViolations.violates(e, UNIQUE_CLIENT_ID);
        if (nameTaken || clientIdTaken) {
            return new ApplicationConflictException(nameTaken, clientIdTaken);
        }
        return e;
    }

    private static Application toDomain(ApplicationEntity entity) {
        return new Application(
                entity.getId(),
                entity.getTenantId(),
                entity.getName(),
                entity.getClientId(),
                entity.getClientSecretHash(),
                entity.getClientType(),
                entity.getProtocol(),
                entity.isSsoEnabled(),
                uris(entity.getRedirectUris(), RedirectUriType.REDIRECT),
                uris(entity.getRedirectUris(), RedirectUriType.POST_LOGOUT));
    }

    private static Set<String> uris(Set<RedirectUri> uris, RedirectUriType type) {
        return uris.stream().filter(uri -> uri.type() == type).map(RedirectUri::uri).collect(Collectors.toSet());
    }
}
