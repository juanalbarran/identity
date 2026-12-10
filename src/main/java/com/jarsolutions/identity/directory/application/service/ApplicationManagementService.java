package com.jarsolutions.identity.directory.application.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.jarsolutions.identity.common.application.port.out.PasswordHasher;
import com.jarsolutions.identity.directory.application.port.in.ApplicationManagementQuery;
import com.jarsolutions.identity.directory.application.port.in.ApplicationSettingsCommand;
import com.jarsolutions.identity.directory.application.port.in.ApplicationWithSecret;
import com.jarsolutions.identity.directory.application.port.in.ManageApplicationsUseCase;
import com.jarsolutions.identity.directory.application.port.in.NewApplicationCommand;
import com.jarsolutions.identity.directory.application.port.in.NotFoundInTenantException;
import com.jarsolutions.identity.directory.application.port.out.LoadApplicationPort;
import com.jarsolutions.identity.directory.application.port.out.SaveApplicationPort;
import com.jarsolutions.identity.directory.domain.application.Application;
import com.jarsolutions.identity.directory.domain.application.ApplicationConflictException;
import com.jarsolutions.identity.directory.domain.application.ApplicationSettings;
import com.jarsolutions.identity.directory.domain.application.ClientSecret;
import com.jarsolutions.identity.directory.domain.application.ClientType;

@Service
@Validated
class ApplicationManagementService implements ApplicationManagementQuery, ManageApplicationsUseCase {

    private final LoadApplicationPort loadApplications;
    private final SaveApplicationPort saveApplications;
    private final PasswordHasher hasher;

    ApplicationManagementService(LoadApplicationPort loadApplications, SaveApplicationPort saveApplications,
            PasswordHasher hasher) {
        this.loadApplications = loadApplications;
        this.saveApplications = saveApplications;
        this.hasher = hasher;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Application> list(UUID tenantId) {
        return loadApplications.findAllByTenantId(tenantId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Application> find(UUID tenantId, UUID applicationId) {
        return loadApplications.findById(applicationId).filter(application -> application.tenantId().equals(tenantId));
    }

    @Override
    @Transactional(readOnly = true)
    public long count(UUID tenantId) {
        return loadApplications.countByTenantId(tenantId);
    }

    @Override
    @Transactional
    public ApplicationWithSecret create(UUID tenantId, NewApplicationCommand command) {
        ApplicationSettings settings = command.settings().toSettings();
        // Checked first so both conflicts are reported at once in the usual case
        boolean nameTaken = loadApplications.findByTenantIdAndName(tenantId, settings.name()).isPresent();
        boolean clientIdTaken = loadApplications.findByClientId(command.clientId()).isPresent();
        if (nameTaken || clientIdTaken) {
            throw new ApplicationConflictException(nameTaken, clientIdTaken);
        }
        String secret = settings.clientType() == ClientType.CONFIDENTIAL ? ClientSecret.generate() : null;
        Application application = Application.register(tenantId, command.clientId(), settings, hash(secret));
        // The unique constraints still decide when two administrators race
        return new ApplicationWithSecret(saveApplications.create(application), secret);
    }

    @Override
    @Transactional
    public ApplicationWithSecret update(UUID tenantId, UUID applicationId, ApplicationSettingsCommand command) {
        Application current = require(tenantId, applicationId);
        ApplicationSettings settings = command.toSettings();
        boolean nameTaken = loadApplications.findByTenantIdAndName(tenantId, settings.name())
                .filter(other -> !other.id().equals(applicationId))
                .isPresent();
        if (nameTaken) {
            throw new ApplicationConflictException(true, false);
        }
        String secret = current.needsNewSecretFor(settings) ? ClientSecret.generate() : null;
        Application changed = current.reconfigure(settings, hash(secret));
        return new ApplicationWithSecret(saveApplications.update(changed), secret);
    }

    @Override
    @Transactional
    public ApplicationWithSecret regenerateSecret(UUID tenantId, UUID applicationId) {
        Application current = require(tenantId, applicationId);
        String secret = ClientSecret.generate();
        Application changed = current.withNewSecret(hasher.hash(secret));
        return new ApplicationWithSecret(saveApplications.update(changed), secret);
    }

    private Application require(UUID tenantId, UUID applicationId) {
        return find(tenantId, applicationId).orElseThrow(() -> new NotFoundInTenantException("application", applicationId));
    }

    private String hash(String secret) {
        return secret == null ? null : hasher.hash(secret);
    }
}
