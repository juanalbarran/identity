package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.jarsolutions.identity.directory.application.port.out.LoadApplicationPort;
import com.jarsolutions.identity.directory.domain.application.Application;

@Component
@Transactional(readOnly = true)
class ApplicationPersistenceAdapter implements LoadApplicationPort {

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

    private static Application toDomain(ApplicationEntity entity) {
        return new Application(
                entity.getId(),
                entity.getTenantId(),
                entity.getName(),
                entity.getClientId(),
                entity.getClientSecretHash(),
                com.jarsolutions.identity.directory.domain.application.ClientType.valueOf(entity.getClientType().name()),
                com.jarsolutions.identity.directory.domain.application.Protocol.valueOf(entity.getProtocol().name()),
                entity.isSsoEnabled(),
                uris(entity.getRedirectUris(), RedirectUriType.REDIRECT),
                uris(entity.getRedirectUris(), RedirectUriType.POST_LOGOUT));
    }

    private static Set<String> uris(Set<RedirectUri> uris, RedirectUriType type) {
        return uris.stream().filter(uri -> uri.type() == type).map(RedirectUri::uri).collect(Collectors.toSet());
    }
}
