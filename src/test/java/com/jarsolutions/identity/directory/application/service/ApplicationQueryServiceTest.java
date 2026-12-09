package com.jarsolutions.identity.directory.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.jarsolutions.identity.directory.application.port.in.ApplicationView;
import com.jarsolutions.identity.directory.application.port.out.LoadApplicationPort;
import com.jarsolutions.identity.directory.domain.application.Application;
import com.jarsolutions.identity.directory.domain.application.ClientType;
import com.jarsolutions.identity.directory.domain.application.Protocol;

class ApplicationQueryServiceTest {

    private static final Application PUBLIC_OIDC = new Application(
            UUID.randomUUID(), UUID.randomUUID(), "Public app", "public-app", null,
            ClientType.PUBLIC, Protocol.OIDC, true,
            Set.of("http://127.0.0.1:3000/callback"), Set.of("http://127.0.0.1:3000/"));
    private static final Application CONFIDENTIAL_OAUTH2 = new Application(
            UUID.randomUUID(), UUID.randomUUID(), "Confidential app", "confidential-app", "{bcrypt}hash",
            ClientType.CONFIDENTIAL, Protocol.OAUTH2, false, Set.of(), Set.of());

    private final ApplicationQueryService service = new ApplicationQueryService(new LoadApplicationPort() {
        @Override
        public Optional<Application> findById(UUID id) {
            return Stream.of(PUBLIC_OIDC, CONFIDENTIAL_OAUTH2).filter(a -> a.id().equals(id)).findFirst();
        }

        @Override
        public Optional<Application> findByClientId(String clientId) {
            return Stream.of(PUBLIC_OIDC, CONFIDENTIAL_OAUTH2).filter(a -> a.clientId().equals(clientId)).findFirst();
        }
    });

    @Test
    void aPublicOidcApplicationBecomesAViewWithItsFlagsSet() {
        assertThat(service.findByClientId("public-app")).contains(new ApplicationView(
                PUBLIC_OIDC.id(), PUBLIC_OIDC.tenantId(), "Public app", "public-app", null,
                true, true, true,
                Set.of("http://127.0.0.1:3000/callback"), Set.of("http://127.0.0.1:3000/")));
    }

    @Test
    void aConfidentialOAuth2ApplicationBecomesAViewWithItsFlagsCleared() {
        assertThat(service.findById(CONFIDENTIAL_OAUTH2.id())).hasValueSatisfying(view -> {
            assertThat(view.publicClient()).isFalse();
            assertThat(view.oidc()).isFalse();
            assertThat(view.ssoEnabled()).isFalse();
            assertThat(view.clientSecretHash()).isEqualTo("{bcrypt}hash");
        });
    }

    @Test
    void anUnknownApplicationIsEmpty() {
        assertThat(service.findByClientId("unknown")).isEmpty();
        assertThat(service.findById(UUID.randomUUID())).isEmpty();
    }
}
