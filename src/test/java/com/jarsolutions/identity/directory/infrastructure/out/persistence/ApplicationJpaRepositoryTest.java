package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

import com.jarsolutions.identity.common.infrastructure.out.persistence.PersistenceFixtures;
import com.jarsolutions.identity.common.infrastructure.out.persistence.PersistenceTest;
import com.jarsolutions.identity.directory.domain.application.ClientType;
import com.jarsolutions.identity.directory.domain.application.Protocol;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.TenantEntity;

@PersistenceTest
class ApplicationJpaRepositoryTest {

    @Autowired
    private ApplicationJpaRepository applications;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private PersistenceFixtures fixtures;

    @Test
    void savesWithRedirectUrisAndFindsByClientId() {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity application = new ApplicationEntity(
                tenant.getId(), "fitness", "fitness-client", ClientType.PUBLIC, Protocol.OIDC);
        application.setSsoEnabled(true);
        application.getRedirectUris().add(new RedirectUri(RedirectUriType.REDIRECT, "https://fit.example/callback"));
        application.getRedirectUris().add(new RedirectUri(RedirectUriType.POST_LOGOUT, "https://fit.example/"));
        applications.saveAndFlush(application);
        entityManager.clear();

        ApplicationEntity found = applications.findByClientId("fitness-client").orElseThrow();

        assertThat(found.getTenantId()).isEqualTo(tenant.getId());
        assertThat(found.getClientType()).isEqualTo(ClientType.PUBLIC);
        assertThat(found.getProtocol()).isEqualTo(Protocol.OIDC);
        assertThat(found.isSsoEnabled()).isTrue();
        assertThat(found.getRedirectUris()).containsExactlyInAnyOrder(
                new RedirectUri(RedirectUriType.REDIRECT, "https://fit.example/callback"),
                new RedirectUri(RedirectUriType.POST_LOGOUT, "https://fit.example/"));
    }

    @Test
    void removingRedirectUriDeletesIt() {
        ApplicationEntity application = fixtures.application(fixtures.tenant(), "fitness");
        application.getRedirectUris().add(new RedirectUri(RedirectUriType.REDIRECT, "https://a.example/cb"));
        application.getRedirectUris().add(new RedirectUri(RedirectUriType.REDIRECT, "https://b.example/cb"));
        applications.saveAndFlush(application);
        entityManager.clear();

        ApplicationEntity loaded = applications.findById(application.getId()).orElseThrow();
        loaded.getRedirectUris().remove(new RedirectUri(RedirectUriType.REDIRECT, "https://a.example/cb"));
        applications.saveAndFlush(loaded);
        entityManager.clear();

        assertThat(applications.findById(application.getId()).orElseThrow().getRedirectUris())
                .containsExactly(new RedirectUri(RedirectUriType.REDIRECT, "https://b.example/cb"));
    }

    @Test
    void findsByTenantAndName() {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity fitness = fixtures.application(tenant, "fitness");
        fixtures.application(tenant, "finance");
        fixtures.application(fixtures.tenant(), "fitness");

        assertThat(applications.findByTenantIdAndName(tenant.getId(), "fitness")).contains(fitness);
        assertThat(applications.findAllByTenantId(tenant.getId()))
                .extracting(ApplicationEntity::getName)
                .containsExactlyInAnyOrder("fitness", "finance");
    }

    @Test
    void rejectsSsoWithoutOpenIdConnect() {
        ApplicationEntity application = confidential(fixtures.tenant(), Protocol.OAUTH2);
        application.setSsoEnabled(true);

        assertRejected(application);
    }

    @Test
    void rejectsServiceToServiceOnPublicClient() {
        ApplicationEntity application = new ApplicationEntity(
                fixtures.tenant().getId(), "spa", "spa-client", ClientType.PUBLIC, Protocol.OIDC);
        application.setServiceToServiceEnabled(true);

        assertRejected(application);
    }

    @Test
    void rejectsPublicClientWithSecret() {
        ApplicationEntity application = new ApplicationEntity(
                fixtures.tenant().getId(), "spa", "spa-client", ClientType.PUBLIC, Protocol.OIDC);
        application.setClientSecretHash("secret-hash");

        assertRejected(application);
    }

    @Test
    void rejectsClientIdUsedByAnotherTenant() {
        applications.saveAndFlush(new ApplicationEntity(
                fixtures.tenant().getId(), "a", "shared-client", ClientType.PUBLIC, Protocol.OIDC));

        assertRejected(new ApplicationEntity(
                fixtures.tenant().getId(), "b", "shared-client", ClientType.PUBLIC, Protocol.OIDC));
    }

    @Test
    void rejectsDuplicateNameInTenant() {
        TenantEntity tenant = fixtures.tenant();
        fixtures.application(tenant, "fitness");

        ApplicationEntity duplicate = confidential(tenant, Protocol.OIDC);
        duplicate.setName("fitness");
        assertRejected(duplicate);
    }

    private ApplicationEntity confidential(TenantEntity tenant, Protocol protocol) {
        ApplicationEntity application = new ApplicationEntity(
                tenant.getId(), "app", "client-" + System.nanoTime(), ClientType.CONFIDENTIAL, protocol);
        application.setClientSecretHash("secret-hash");
        return application;
    }

    private void assertRejected(ApplicationEntity application) {
        assertThatThrownBy(() -> applications.saveAndFlush(application))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
