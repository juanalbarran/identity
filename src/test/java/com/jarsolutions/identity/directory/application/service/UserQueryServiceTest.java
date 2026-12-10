package com.jarsolutions.identity.directory.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.jarsolutions.identity.directory.application.port.in.UserView;
import com.jarsolutions.identity.directory.domain.user.User;

class UserQueryServiceTest {

    private static final User ALICE = new User(
            UUID.randomUUID(), UUID.randomUUID(), "alice", "alice@example.com", true, "{bcrypt}hash", false);

    private final InMemoryDirectory directory = new InMemoryDirectory();
    private final UserQueryService service = new UserQueryService(directory.users);

    @BeforeEach
    void setUp() {
        directory.add(ALICE);
    }

    @Test
    void aUserBecomesAViewWithEveryField() {
        UserView expected = new UserView(
                ALICE.id(), ALICE.tenantId(), "alice", "alice@example.com", true, "{bcrypt}hash", false);

        assertThat(service.findById(ALICE.id())).contains(expected);
        assertThat(service.findByTenantIdAndUsername(ALICE.tenantId(), "alice")).contains(expected);
    }

    @Test
    void aUserOfAnotherTenantIsEmpty() {
        assertThat(service.findByTenantIdAndUsername(UUID.randomUUID(), "alice")).isEmpty();
    }
}
