package com.jarsolutions.identity.authentication.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.jarsolutions.identity.directory.application.port.out.LoadAccessPort;
import com.jarsolutions.identity.directory.application.port.out.LoadUserPort;
import com.jarsolutions.identity.directory.domain.user.User;

/** Who a token is about, with the ports replaced by in-memory stubs. */
class TokenSubjectServiceTest {

    private final UUID tenantId = UUID.randomUUID();
    private final UUID applicationId = UUID.randomUUID();
    private final Map<UUID, User> users = new HashMap<>();
    private final Set<String> access = new HashSet<>();

    private final TokenSubjectService service = new TokenSubjectService(
            new LoadUserPort() {
                @Override
                public Optional<User> findById(UUID id) {
                    return Optional.ofNullable(users.get(id));
                }

                @Override
                public Optional<User> findByTenantIdAndUsername(UUID tenant, String username) {
                    return users.values().stream()
                            .filter(u -> u.tenantId().equals(tenant) && u.username().equals(username))
                            .findFirst();
                }
            },
            new LoadAccessPort() {
                @Override
                public boolean hasAccess(UUID userId, UUID application) {
                    return access.contains(userId + "/" + application);
                }

                @Override
                public Set<String> permissionNames(UUID userId, UUID application) {
                    return Set.of("p");
                }
            });

    @Test
    void tokenSubjectIsEmptyForADisabledUser() {
        User enabled = user("frank", true);
        User disabled = user("grace", false);
        grant(enabled);
        grant(disabled);

        assertThat(service.tokenSubject(enabled.id(), applicationId)).hasValueSatisfying(subject ->
                assertThat(subject.permissions()).containsExactly("p"));
        assertThat(service.tokenSubject(disabled.id(), applicationId)).isEmpty();
    }

    private User user(String username, boolean enabled) {
        User user = new User(UUID.randomUUID(), tenantId, username, null, false, "hash:pw", enabled);
        users.put(user.id(), user);
        return user;
    }

    private void grant(User user) {
        access.add(user.id() + "/" + applicationId);
    }
}
