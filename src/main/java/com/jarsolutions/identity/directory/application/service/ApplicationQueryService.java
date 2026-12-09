package com.jarsolutions.identity.directory.application.service;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jarsolutions.identity.directory.application.port.in.ApplicationQuery;
import com.jarsolutions.identity.directory.application.port.in.ApplicationView;
import com.jarsolutions.identity.directory.application.port.out.LoadApplicationPort;
import com.jarsolutions.identity.directory.domain.application.Application;

@Service
@Transactional(readOnly = true)
class ApplicationQueryService implements ApplicationQuery {

    private final LoadApplicationPort applications;

    ApplicationQueryService(LoadApplicationPort applications) {
        this.applications = applications;
    }

    @Override
    public Optional<ApplicationView> findById(UUID id) {
        return applications.findById(id).map(ApplicationQueryService::view);
    }

    @Override
    public Optional<ApplicationView> findByClientId(String clientId) {
        return applications.findByClientId(clientId).map(ApplicationQueryService::view);
    }

    private static ApplicationView view(Application application) {
        return new ApplicationView(
                application.id(),
                application.tenantId(),
                application.name(),
                application.clientId(),
                application.clientSecretHash(),
                application.isPublicClient(),
                application.isOidc(),
                application.ssoEnabled(),
                application.redirectUris(),
                application.postLogoutRedirectUris());
    }
}
