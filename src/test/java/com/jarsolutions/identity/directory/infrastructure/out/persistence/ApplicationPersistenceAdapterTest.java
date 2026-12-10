package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

import com.jarsolutions.identity.common.infrastructure.out.persistence.PersistenceFixtures;
import com.jarsolutions.identity.common.infrastructure.out.persistence.PersistenceTest;
import com.jarsolutions.identity.directory.domain.application.Application;
import com.jarsolutions.identity.directory.domain.application.ApplicationConflictException;
import com.jarsolutions.identity.directory.domain.application.ApplicationSettings;
import com.jarsolutions.identity.directory.domain.application.ClientType;
import com.jarsolutions.identity.directory.domain.application.Protocol;

@PersistenceTest
@Import(ApplicationPersistenceAdapter.class)
class ApplicationPersistenceAdapterTest {

    @Autowired
    private ApplicationPersistenceAdapter adapter;

    @Autowired
    private PersistenceFixtures fixtures;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void createsAnApplicationWithItsRedirectUris() {
        UUID tenantId = fixtures.tenant().getId();

        Application created = adapter.create(application(tenantId, "client-" + UUID.randomUUID(), "App"));
        entityManager.clear();

        assertThat(created.id()).isNotNull();
        assertThat(adapter.findById(created.id())).contains(created);
        assertThat(created.redirectUris()).containsExactly("https://app.example.com/callback");
        assertThat(created.postLogoutRedirectUris()).containsExactly("https://app.example.com/");
        assertThat(adapter.findByTenantIdAndName(tenantId, "App")).contains(created);
        assertThat(adapter.countByTenantId(tenantId)).isEqualTo(1);
    }

    @Test
    void updatesTheSettingsSecretAndRedirectUrisButNeverTheClientId() {
        UUID tenantId = fixtures.tenant().getId();
        Application created = adapter.create(application(tenantId, "client-" + UUID.randomUUID(), "App"));

        Application changed = created.reconfigure(new ApplicationSettings("Renamed", ClientType.PUBLIC,
                Protocol.OAUTH2, false, Set.of("http://127.0.0.1:3000/callback", "https://app.example.com/new"),
                Set.of()), null);
        adapter.update(changed);
        entityManager.flush();
        entityManager.clear();

        Application stored = adapter.findById(created.id()).orElseThrow();
        assertThat(stored).isEqualTo(changed);
        assertThat(stored.clientId()).isEqualTo(created.clientId());
        assertThat(stored.clientSecretHash()).isNull();
    }

    @Test
    void listsTheTenantsApplicationsByName() {
        UUID tenantId = fixtures.tenant().getId();
        UUID otherTenantId = fixtures.tenant().getId();
        adapter.create(application(tenantId, "client-" + UUID.randomUUID(), "Beta"));
        adapter.create(application(tenantId, "client-" + UUID.randomUUID(), "Alpha"));
        adapter.create(application(otherTenantId, "client-" + UUID.randomUUID(), "Other"));

        assertThat(adapter.findAllByTenantId(tenantId)).extracting(Application::name).containsExactly("Alpha", "Beta");
    }

    @Test
    void aTakenClientIdViolatingTheConstraintBecomesTheDomainException() {
        String clientId = "client-" + UUID.randomUUID();
        adapter.create(application(fixtures.tenant().getId(), clientId, "App"));

        assertThatThrownBy(() -> adapter.create(application(fixtures.tenant().getId(), clientId, "Other")))
                .isInstanceOfSatisfying(ApplicationConflictException.class, e -> {
                    assertThat(e.clientIdTaken()).isTrue();
                    assertThat(e.nameTaken()).isFalse();
                });
    }

    @Test
    void aTakenNameOnUpdateBecomesTheDomainException() {
        UUID tenantId = fixtures.tenant().getId();
        adapter.create(application(tenantId, "client-" + UUID.randomUUID(), "Taken"));
        Application other = adapter.create(application(tenantId, "client-" + UUID.randomUUID(), "Other"));

        Application renamed = other.reconfigure(new ApplicationSettings("Taken", ClientType.CONFIDENTIAL,
                Protocol.OIDC, true, other.redirectUris(), Set.of()), null);
        assertThatThrownBy(() -> adapter.update(renamed))
                .isInstanceOfSatisfying(ApplicationConflictException.class, e -> assertThat(e.nameTaken()).isTrue());
    }

    private static Application application(UUID tenantId, String clientId, String name) {
        return Application.register(tenantId, clientId, new ApplicationSettings(name, ClientType.CONFIDENTIAL,
                Protocol.OIDC, true, Set.of("https://app.example.com/callback"), Set.of("https://app.example.com/")),
                "{bcrypt}hash");
    }
}
