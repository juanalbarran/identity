package com.jarsolutions.identity.directory.domain.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class ApplicationTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final Set<String> CALLBACK = Set.of("https://app.example.com/callback");

    @Test
    void singleSignOnRequiresOpenIdConnect() {
        assertThatThrownBy(() -> settings(ClientType.PUBLIC, Protocol.OAUTH2, true))
                .isInstanceOf(InvalidApplicationException.class)
                .hasMessageContaining("requires OpenID Connect");
        assertThat(settings(ClientType.PUBLIC, Protocol.OIDC, true).ssoEnabled()).isTrue();
        assertThat(settings(ClientType.PUBLIC, Protocol.OAUTH2, false).ssoEnabled()).isFalse();
    }

    @Test
    void settingsNeedAtLeastOneValidRedirectUri() {
        assertThatThrownBy(() -> new ApplicationSettings("App", ClientType.PUBLIC, Protocol.OIDC, false,
                Set.of(), Set.of()))
                .isInstanceOf(InvalidApplicationException.class);
        assertThatThrownBy(() -> new ApplicationSettings("App", ClientType.PUBLIC, Protocol.OIDC, false,
                Set.of("http://app.example.com/callback"), Set.of()))
                .isInstanceOf(InvalidApplicationException.class);
        assertThatThrownBy(() -> new ApplicationSettings("App", ClientType.PUBLIC, Protocol.OIDC, false,
                CALLBACK, Set.of("https://app.example.com/#bye")))
                .isInstanceOf(InvalidApplicationException.class);
    }

    @Test
    void aConfidentialClientIsRegisteredWithASecretAndAPublicOneWithout() {
        Application confidential = Application.register(TENANT, "server-app",
                settings(ClientType.CONFIDENTIAL, Protocol.OIDC, false), "{bcrypt}hash");
        Application browser = Application.register(TENANT, "browser-app",
                settings(ClientType.PUBLIC, Protocol.OIDC, false), null);

        assertThat(confidential.id()).isNull();
        assertThat(confidential.clientSecretHash()).isEqualTo("{bcrypt}hash");
        assertThat(browser.clientSecretHash()).isNull();
        assertThatThrownBy(() -> Application.register(TENANT, "x",
                settings(ClientType.CONFIDENTIAL, Protocol.OIDC, false), null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Application.register(TENANT, "x",
                settings(ClientType.PUBLIC, Protocol.OIDC, false), "{bcrypt}hash"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void reconfiguringKeepsTheIdentityAndTheSecretOfAConfidentialClient() {
        Application application = stored(ClientType.CONFIDENTIAL, "{bcrypt}old");
        ApplicationSettings renamed = new ApplicationSettings("Renamed", ClientType.CONFIDENTIAL, Protocol.OAUTH2,
                false, Set.of("https://new.example.com/callback"), Set.of("https://new.example.com/"));

        assertThat(application.needsNewSecretFor(renamed)).isFalse();
        Application changed = application.reconfigure(renamed, null);

        assertThat(changed.id()).isEqualTo(application.id());
        assertThat(changed.tenantId()).isEqualTo(TENANT);
        assertThat(changed.clientId()).isEqualTo(application.clientId());
        assertThat(changed.name()).isEqualTo("Renamed");
        assertThat(changed.protocol()).isEqualTo(Protocol.OAUTH2);
        assertThat(changed.clientSecretHash()).isEqualTo("{bcrypt}old");
        assertThat(changed.redirectUris()).containsExactly("https://new.example.com/callback");
        assertThat(changed.postLogoutRedirectUris()).containsExactly("https://new.example.com/");
    }

    @Test
    void becomingPublicDropsTheSecret() {
        Application changed = stored(ClientType.CONFIDENTIAL, "{bcrypt}old")
                .reconfigure(settings(ClientType.PUBLIC, Protocol.OIDC, true), null);

        assertThat(changed.isPublicClient()).isTrue();
        assertThat(changed.clientSecretHash()).isNull();
    }

    @Test
    void becomingConfidentialNeedsANewSecret() {
        Application application = stored(ClientType.PUBLIC, null);
        ApplicationSettings confidential = settings(ClientType.CONFIDENTIAL, Protocol.OIDC, false);

        assertThat(application.needsNewSecretFor(confidential)).isTrue();
        assertThatThrownBy(() -> application.reconfigure(confidential, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(application.reconfigure(confidential, "{bcrypt}new").clientSecretHash()).isEqualTo("{bcrypt}new");
    }

    @Test
    void anUnneededSecretIsRefused() {
        assertThatThrownBy(() -> stored(ClientType.CONFIDENTIAL, "{bcrypt}old")
                .reconfigure(settings(ClientType.CONFIDENTIAL, Protocol.OIDC, false), "{bcrypt}new"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void onlyAConfidentialClientGetsANewSecret() {
        assertThat(stored(ClientType.CONFIDENTIAL, "{bcrypt}old").withNewSecret("{bcrypt}new").clientSecretHash())
                .isEqualTo("{bcrypt}new");
        assertThatThrownBy(() -> stored(ClientType.PUBLIC, null).withNewSecret("{bcrypt}new"))
                .isInstanceOf(InvalidApplicationException.class);
    }

    @Test
    void generatedSecretsAreLongAndDifferent() {
        String first = ClientSecret.generate();

        assertThat(first).hasSize(43).matches("[A-Za-z0-9_-]+");
        assertThat(ClientSecret.generate()).isNotEqualTo(first);
    }

    private static ApplicationSettings settings(ClientType clientType, Protocol protocol, boolean sso) {
        return new ApplicationSettings("App", clientType, protocol, sso, CALLBACK, Set.of());
    }

    private static Application stored(ClientType clientType, String secretHash) {
        return new Application(UUID.randomUUID(), TENANT, "App", "app", secretHash, clientType, Protocol.OIDC,
                false, CALLBACK, Set.of());
    }
}
