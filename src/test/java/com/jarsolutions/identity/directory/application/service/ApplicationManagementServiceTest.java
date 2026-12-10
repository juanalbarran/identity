package com.jarsolutions.identity.directory.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.jarsolutions.identity.directory.application.port.in.ApplicationSettingsCommand;
import com.jarsolutions.identity.directory.application.port.in.ApplicationWithSecret;
import com.jarsolutions.identity.directory.application.port.in.NewApplicationCommand;
import com.jarsolutions.identity.directory.application.port.in.NotFoundInTenantException;
import com.jarsolutions.identity.directory.domain.application.Application;
import com.jarsolutions.identity.directory.domain.application.ApplicationConflictException;
import com.jarsolutions.identity.directory.domain.application.ClientType;
import com.jarsolutions.identity.directory.domain.application.InvalidApplicationException;
import com.jarsolutions.identity.directory.domain.application.Protocol;

/** The application management rules, with the ports replaced by an in-memory directory. */
class ApplicationManagementServiceTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final UUID OTHER_TENANT = UUID.randomUUID();

    private final InMemoryDirectory directory = new InMemoryDirectory();
    private final FakePasswordHasher hasher = new FakePasswordHasher();
    private final ApplicationManagementService service =
            new ApplicationManagementService(directory.applications, directory.applications, hasher);

    @Test
    void aConfidentialClientIsCreatedWithASecretShownOnceAndStoredHashed() {
        ApplicationWithSecret created = service.create(TENANT, command("server-app", "Server", ClientType.CONFIDENTIAL));

        assertThat(created.clientSecret()).hasSize(43);
        Application stored = directory.applications.findById(created.application().id()).orElseThrow();
        assertThat(stored.tenantId()).isEqualTo(TENANT);
        assertThat(stored.clientId()).isEqualTo("server-app");
        assertThat(stored.clientSecretHash()).isEqualTo("hashed:" + created.clientSecret());
    }

    @Test
    void aPublicClientIsCreatedWithoutASecret() {
        ApplicationWithSecret created = service.create(TENANT, command("spa", "Browser app", ClientType.PUBLIC));

        assertThat(created.clientSecret()).isNull();
        assertThat(created.application().clientSecretHash()).isNull();
    }

    @Test
    void aTakenNameAndClientIdAreReportedTogether() {
        service.create(TENANT, command("taken", "Taken", ClientType.PUBLIC));

        assertThatThrownBy(() -> service.create(TENANT, command("taken", "Taken", ClientType.PUBLIC)))
                .isInstanceOfSatisfying(ApplicationConflictException.class, e -> {
                    assertThat(e.nameTaken()).isTrue();
                    assertThat(e.clientIdTaken()).isTrue();
                });
    }

    @Test
    void namesAreUniquePerTenantButClientIdsAcrossTenants() {
        service.create(TENANT, command("first", "Shared name", ClientType.PUBLIC));

        assertThat(service.create(OTHER_TENANT, command("second", "Shared name", ClientType.PUBLIC)).application())
                .isNotNull();
        assertThatThrownBy(() -> service.create(OTHER_TENANT, command("first", "Another", ClientType.PUBLIC)))
                .isInstanceOfSatisfying(ApplicationConflictException.class, e -> {
                    assertThat(e.nameTaken()).isFalse();
                    assertThat(e.clientIdTaken()).isTrue();
                });
    }

    @Test
    void updatingKeepsTheClientIdAndTheSecret() {
        Application created = service.create(TENANT, command("server-app", "Server", ClientType.CONFIDENTIAL))
                .application();

        ApplicationWithSecret updated = service.update(TENANT, created.id(), settings("Renamed", ClientType.CONFIDENTIAL));

        assertThat(updated.clientSecret()).isNull();
        assertThat(updated.application().name()).isEqualTo("Renamed");
        assertThat(updated.application().clientId()).isEqualTo("server-app");
        assertThat(updated.application().clientSecretHash()).isEqualTo(created.clientSecretHash());
    }

    @Test
    void updatingToANameOfAnotherApplicationIsAConflictButKeepingItsOwnIsNot() {
        service.create(TENANT, command("first", "First", ClientType.PUBLIC));
        Application second = service.create(TENANT, command("second", "Second", ClientType.PUBLIC)).application();

        assertThat(service.update(TENANT, second.id(), settings("Second", ClientType.PUBLIC)).application().name())
                .isEqualTo("Second");
        assertThatThrownBy(() -> service.update(TENANT, second.id(), settings("First", ClientType.PUBLIC)))
                .isInstanceOfSatisfying(ApplicationConflictException.class, e -> assertThat(e.nameTaken()).isTrue());
    }

    @Test
    void aClientThatBecomesConfidentialGetsASecretAndOneThatBecomesPublicLosesIt() {
        Application created = service.create(TENANT, command("app", "App", ClientType.PUBLIC)).application();

        ApplicationWithSecret confidential = service.update(TENANT, created.id(), settings("App", ClientType.CONFIDENTIAL));
        assertThat(confidential.clientSecret()).isNotNull();
        assertThat(confidential.application().clientSecretHash()).isEqualTo("hashed:" + confidential.clientSecret());

        ApplicationWithSecret again = service.update(TENANT, created.id(), settings("App", ClientType.PUBLIC));
        assertThat(again.clientSecret()).isNull();
        assertThat(again.application().clientSecretHash()).isNull();
    }

    @Test
    void regeneratingReplacesTheSecret() {
        ApplicationWithSecret created = service.create(TENANT, command("app", "App", ClientType.CONFIDENTIAL));

        ApplicationWithSecret regenerated = service.regenerateSecret(TENANT, created.application().id());

        assertThat(regenerated.clientSecret()).isNotEqualTo(created.clientSecret());
        assertThat(directory.applications.findById(created.application().id()).orElseThrow().clientSecretHash())
                .isEqualTo("hashed:" + regenerated.clientSecret());
    }

    @Test
    void aPublicClientHasNoSecretToRegenerate() {
        Application created = service.create(TENANT, command("app", "App", ClientType.PUBLIC)).application();

        assertThatThrownBy(() -> service.regenerateSecret(TENANT, created.id()))
                .isInstanceOf(InvalidApplicationException.class);
    }

    @Test
    void anApplicationOfAnotherTenantIsNotFound() {
        Application foreign = service.create(OTHER_TENANT, command("foreign", "Foreign", ClientType.CONFIDENTIAL))
                .application();

        assertThat(service.find(TENANT, foreign.id())).isEmpty();
        assertThat(service.list(TENANT)).isEmpty();
        assertThat(service.count(OTHER_TENANT)).isEqualTo(1);
        assertThatThrownBy(() -> service.update(TENANT, foreign.id(), settings("Mine", ClientType.PUBLIC)))
                .isInstanceOf(NotFoundInTenantException.class);
        assertThatThrownBy(() -> service.regenerateSecret(TENANT, foreign.id()))
                .isInstanceOf(NotFoundInTenantException.class);
        assertThat(directory.applications.findById(foreign.id()).orElseThrow().name()).isEqualTo("Foreign");
    }

    @Test
    void theListIsSortedByName() {
        service.create(TENANT, command("b", "Beta", ClientType.PUBLIC));
        service.create(TENANT, command("a", "Alpha", ClientType.PUBLIC));

        assertThat(service.list(TENANT)).extracting(Application::name).containsExactly("Alpha", "Beta");
    }

    private static NewApplicationCommand command(String clientId, String name, ClientType clientType) {
        return new NewApplicationCommand(clientId, settings(name, clientType));
    }

    private static ApplicationSettingsCommand settings(String name, ClientType clientType) {
        return new ApplicationSettingsCommand(name, clientType, Protocol.OIDC, true,
                Set.of("https://app.example.com/callback"), Set.of());
    }
}
