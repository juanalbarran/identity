package com.jarsolutions.identity.directory.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.jarsolutions.identity.directory.application.port.in.AccessStatus;
import com.jarsolutions.identity.directory.application.port.out.LoadAccessPort;
import com.jarsolutions.identity.directory.application.port.out.LoadUserPort;
import com.jarsolutions.identity.directory.domain.user.User;

class AccessQueryServiceTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final UUID APPLICATION = UUID.randomUUID();
    private static final User ENABLED = user(true);
    private static final User DISABLED = user(false);
    private static final User NOT_GRANTED = user(true);

    private final AccessQueryService service = new AccessQueryService(
            new LoadUserPort() {
                @Override
                public Optional<User> findById(UUID id) {
                    return Set.of(ENABLED, DISABLED, NOT_GRANTED).stream().filter(u -> u.id().equals(id)).findFirst();
                }

                @Override
                public Optional<User> findByTenantIdAndUsername(UUID tenantId, String username) {
                    return Optional.empty();
                }
            },
            new LoadAccessPort() {
                @Override
                public boolean hasAccess(UUID userId, UUID applicationId) {
                    return applicationId.equals(APPLICATION) && !userId.equals(NOT_GRANTED.id());
                }

                @Override
                public Set<String> permissionNames(UUID userId, UUID applicationId) {
                    return Set.of();
                }
            });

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
