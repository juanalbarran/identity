package com.jarsolutions.identity.issuance.infrastructure.out.directory;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.jarsolutions.identity.directory.application.port.in.ApplicationQuery;
import com.jarsolutions.identity.directory.application.port.in.ApplicationView;
import com.jarsolutions.identity.issuance.application.port.out.LoadClientApplicationPort;
import com.jarsolutions.identity.issuance.domain.client.ClientApplication;

/** Reads the directory's applications as clients of the authorization server. */
@Component
class DirectoryClientsAdapter implements LoadClientApplicationPort {

    private final ApplicationQuery applications;

    DirectoryClientsAdapter(ApplicationQuery applications) {
        this.applications = applications;
    }

    @Override
    public Optional<ClientApplication> findById(UUID id) {
        return applications.findById(id).map(DirectoryClientsAdapter::client);
    }

    @Override
    public Optional<ClientApplication> findByClientId(String clientId) {
        return applications.findByClientId(clientId).map(DirectoryClientsAdapter::client);
    }

    private static ClientApplication client(ApplicationView application) {
        return new ClientApplication(
                application.id(),
                application.clientId(),
                application.name(),
                application.clientSecretHash(),
                application.publicClient(),
                application.oidc(),
                application.redirectUris(),
                application.postLogoutRedirectUris());
    }
}
