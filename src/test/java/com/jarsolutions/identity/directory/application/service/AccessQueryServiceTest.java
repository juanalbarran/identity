package com.jarsolutions.identity.directory.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.jarsolutions.identity.directory.application.port.in.AccessStatus;
import com.jarsolutions.identity.directory.domain.application.Application;
import com.jarsolutions.identity.directory.domain.application.ClientType;
import com.jarsolutions.identity.directory.domain.application.Protocol;
import com.jarsolutions.identity.directory.domain.user.User;

class AccessQueryServiceTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final UUID APPLICATION = UUID.randomUUID();
    private static final User ENABLED = user(true);
    private static final User DISABLED = user(false);
    private static final User NOT_GRANTED = user(true);

    private final InMemoryDirectory directory = new InMemoryDirectory();
    private final AccessQueryService service = new AccessQueryService(directory.users, directory.access);

    @BeforeEach
    void setUp() {
        directory.add(new Application(APPLICATION, TENANT, "App", "app", null, ClientType.PUBLIC, Protocol.OIDC,
                false, Set.of("https://app.example.com/callback"), Set.of()));
        for (User user : List.of(ENABLED, DISABLED, NOT_GRANTED)) {
            directory.add(user);
        }
        directory.access.grant(TENANT, ENABLED.id(), APPLICATION);
        directory.access.grant(TENANT, DISABLED.id(), APPLICATION);
    }

    @Test
    void theStatusFollowsTheUsersAccessDecision() {
        assertThat(service.accessStatus(ENABLED.id(), APPLICATION)).isEqualTo(AccessStatus.ALLOWED);
        assertThat(service.accessStatus(DISABLED.id(), APPLICATION)).isEqualTo(AccessStatus.USER_DISABLED);
        assertThat(service.accessStatus(NOT_GRANTED.id(), APPLICATION)).isEqualTo(AccessStatus.NOT_GRANTED);
    }

    @Test
    void anUnknownUserHasAStatusOfItsOwn() {
        assertThat(service.accessStatus(UUID.randomUUID(), APPLICATION)).isEqualTo(AccessStatus.UNKNOWN_USER);
    }

    private static User user(boolean enabled) {
        return new User(UUID.randomUUID(), TENANT, "user", null, false, "hash", enabled);
    }
}
