package com.jarsolutions.identity.issuance.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.jarsolutions.identity.issuance.application.port.out.LoadTokenUserPort;
import com.jarsolutions.identity.issuance.domain.token.TokenUser;

/** Who a token is about, with the port replaced by an in-memory stub. */
class TokenSubjectServiceTest {

    private final UUID tenantId = UUID.randomUUID();
    private final UUID applicationId = UUID.randomUUID();
    private final Map<UUID, TokenUser> users = new HashMap<>();
    private final Set<String> access = new HashSet<>();
    private final Set<UUID> disabled = new HashSet<>();

    private final TokenSubjectService service = new TokenSubjectService(new LoadTokenUserPort() {
        @Override
        public Optional<TokenUser> findById(UUID id) {
            return Optional.ofNullable(users.get(id));
        }

        @Override
        public boolean mayUse(UUID userId, UUID application) {
            return !disabled.contains(userId) && access.contains(userId + "/" + application);
        }

        @Override
        public Set<String> permissionNames(UUID userId, UUID application) {
            return Set.of("p");
        }
    });

    @Test
    void tokenSubjectIsEmptyForADisabledUser() {
        TokenUser enabled = user("frank", true);
        TokenUser disabled = user("grace", false);
        grant(enabled);
        grant(disabled);

        assertThat(service.tokenSubject(enabled.id(), applicationId)).hasValueSatisfying(subject ->
                assertThat(subject.permissions()).containsExactly("p"));
        assertThat(service.tokenSubject(disabled.id(), applicationId)).isEmpty();
    }

    private TokenUser user(String username, boolean enabled) {
        TokenUser user = new TokenUser(UUID.randomUUID(), tenantId, username, null, false);
        users.put(user.id(), user);
        if (!enabled) {
            disabled.add(user.id());
        }
        return user;
    }

    private void grant(TokenUser user) {
        access.add(user.id() + "/" + applicationId);
    }
}
