package com.jarsolutions.identity.directory.domain.user;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.jarsolutions.identity.directory.domain.access.AccessDecision;

class UserTest {

    @Test
    void anEnabledUserMayUseOnlyTheApplicationsTheyWereGranted() {
        User user = user(true);

        assertThat(user.accessTo(true)).isEqualTo(AccessDecision.ALLOWED);
        assertThat(user.accessTo(false)).isEqualTo(AccessDecision.NOT_GRANTED);
    }

    @Test
    void aDisabledUserMayUseNoApplicationEvenWithAGrant() {
        User user = user(false);

        assertThat(user.accessTo(true)).isEqualTo(AccessDecision.USER_DISABLED);
        assertThat(user.accessTo(false)).isEqualTo(AccessDecision.USER_DISABLED);
    }

    @Test
    void aNewUserIsEnabledWithAnUnverifiedEmailAndNoIdYet() {
        User user = User.create(UUID.randomUUID(), "alice", "alice@example.com", "hash");

        assertThat(user.id()).isNull();
        assertThat(user.enabled()).isTrue();
        assertThat(user.emailVerified()).isFalse();
    }

    @Test
    void aChangedEmailIsNoLongerVerifiedButAnUnchangedOneIs() {
        User verified = new User(UUID.randomUUID(), UUID.randomUUID(), "alice", "alice@example.com", true, "hash", true);

        assertThat(verified.withEmail("alice@example.com").emailVerified()).isTrue();
        assertThat(verified.withEmail("alice@other.example").emailVerified()).isFalse();
        assertThat(verified.withEmail(null)).satisfies(user -> {
            assertThat(user.email()).isNull();
            assertThat(user.emailVerified()).isFalse();
        });
    }

    @Test
    void disablingAndChangingThePasswordKeepEverythingElse() {
        User user = user(true);

        User disabled = user.withEnabled(false);
        assertThat(disabled.enabled()).isFalse();
        assertThat(disabled.withEnabled(true)).isEqualTo(user);
        assertThat(user.withPasswordHash("new").passwordHash()).isEqualTo("new");
        assertThat(user.withPasswordHash("new").withPasswordHash("hash")).isEqualTo(user);
    }

    private static User user(boolean enabled) {
        return new User(UUID.randomUUID(), UUID.randomUUID(), "alice", null, false, "hash", enabled);
    }
}
