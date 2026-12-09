package com.jarsolutions.identity.authentication.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class UserSessionTest {

    private final UUID tenantId = UUID.randomUUID();
    private final UserAccount user = new UserAccount(UUID.randomUUID(), tenantId, "alice", "hash");
    private final SignInApplication sso = application(tenantId, true);
    private final SignInApplication otherSso = application(tenantId, true);
    private final SignInApplication noSso = application(tenantId, false);

    @Test
    void theSameApplicationAlwaysReusesTheSession() {
        assertThat(new UserSession(user, noSso).mayBeReusedFor(noSso)).isTrue();
    }

    @Test
    void anotherApplicationReusesTheSessionOnlyWhenBothTakePartInSingleSignOn() {
        assertThat(new UserSession(user, sso).mayBeReusedFor(otherSso)).isTrue();
        assertThat(new UserSession(user, sso).mayBeReusedFor(noSso)).isFalse();
        assertThat(new UserSession(user, noSso).mayBeReusedFor(sso)).isFalse();
    }

    @Test
    void anApplicationOfAnotherTenantNeverReusesTheSession() {
        SignInApplication foreign = application(UUID.randomUUID(), true);

        assertThat(new UserSession(user, sso).mayBeReusedFor(foreign)).isFalse();
    }

    private static SignInApplication application(UUID tenantId, boolean ssoEnabled) {
        return new SignInApplication(UUID.randomUUID(), tenantId, "app", ssoEnabled);
    }
}
