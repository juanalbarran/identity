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

    private static User user(boolean enabled) {
        return new User(UUID.randomUUID(), UUID.randomUUID(), "alice", null, false, "hash", enabled);
    }
}
