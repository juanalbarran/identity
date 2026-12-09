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
import com.jarsolutions.identity.directory.application.port.out.LoadApplicationPort;
import com.jarsolutions.identity.directory.domain.application.Application;
import com.jarsolutions.identity.directory.domain.application.ClientType;
import com.jarsolutions.identity.directory.domain.application.Protocol;
import com.jarsolutions.identity.authentication.domain.AuthenticationResult;
import com.jarsolutions.identity.authentication.domain.SignInRejection;
import com.jarsolutions.identity.common.application.port.out.PasswordHasher;
import com.jarsolutions.identity.directory.application.port.out.LoadUserPort;
import com.jarsolutions.identity.directory.domain.user.User;

/** The sign-in rules, with the ports replaced by in-memory stubs. */
class AuthenticationServiceTest {

    private final UUID tenantId = UUID.randomUUID();
    private final Application app = application("app", true);
    private final Map<String, Application> applications = new HashMap<>(Map.of(app.clientId(), app));
    private final Map<UUID, User> users = new HashMap<>();
    private final Set<String> access = new HashSet<>();
    private final CountingHasher hasher = new CountingHasher();

    private final AuthenticationService service = new AuthenticationService(
            new LoadApplicationPort() {
                @Override
                public Optional<Application> findById(UUID id) {
                    return applications.values().stream().filter(a -> a.id().equals(id)).findFirst();
                }

                @Override
                public Optional<Application> findByClientId(String clientId) {
                    return Optional.ofNullable(applications.get(clientId));
                }
            },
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
                public boolean hasAccess(UUID userId, UUID applicationId) {
                    return access.contains(userId + "/" + applicationId);
                }

                @Override
                public Set<String> permissionNames(UUID userId, UUID applicationId) {
                    return Set.of("p");
                }
            },
            hasher);

    @Test
    void authenticatesAUserWithAccess() {
        User user = user("alice", true);
        grant(user, app);

        AuthenticationResult result = service.authenticate("app", "  Alice ", "pw");

        assertThat(result).isInstanceOfSatisfying(AuthenticationResult.Authenticated.class, authenticated -> {
            assertThat(authenticated.user().userId()).isEqualTo(user.id());
            assertThat(authenticated.user().tenantId()).isEqualTo(tenantId);
        });
    }

    @Test
    void unknownUserAndWrongPasswordAreTheSameRejectionAndBothCheckAPassword() {
        grant(user("alice", true), app);
        hasher.checks = 0;

        assertThat(service.authenticate("app", "alice", "wrong")).isEqualTo(rejected(SignInRejection.BAD_CREDENTIALS));
        assertThat(service.authenticate("app", "nobody", "pw")).isEqualTo(rejected(SignInRejection.BAD_CREDENTIALS));
        assertThat(hasher.checks).isEqualTo(2);
    }

    @Test
    void rejectsUnknownClientDisabledUserAndUserWithoutAccess() {
        user("bob", false);
        user("carol", true);

        assertThat(service.authenticate("other", "bob", "pw")).isEqualTo(rejected(SignInRejection.UNKNOWN_CLIENT));
        assertThat(service.authenticate(null, "bob", "pw")).isEqualTo(rejected(SignInRejection.UNKNOWN_CLIENT));
        assertThat(service.authenticate("app", "bob", "pw")).isEqualTo(rejected(SignInRejection.DISABLED));
        assertThat(service.authenticate("app", "carol", "pw")).isEqualTo(rejected(SignInRejection.NO_ACCESS));
    }

    @Test
    void sessionIsReusedOnlyWhereSingleSignOnAllowsIt() {
        Application otherSso = application("other-sso", true);
        Application noSso = application("no-sso", false);
        applications.put(otherSso.clientId(), otherSso);
        applications.put(noSso.clientId(), noSso);
        User user = user("dave", true);
        grant(user, app);
        grant(user, otherSso);
        grant(user, noSso);

        assertThat(service.canReuseSession(user.id(), Optional.of("app"), "app")).isTrue();
        assertThat(service.canReuseSession(user.id(), Optional.of("app"), "other-sso")).isTrue();
        assertThat(service.canReuseSession(user.id(), Optional.of("app"), "no-sso")).isFalse();
        assertThat(service.canReuseSession(user.id(), Optional.of("no-sso"), "app")).isFalse();
        assertThat(service.canReuseSession(user.id(), Optional.of("no-sso"), "no-sso")).isTrue();
        assertThat(service.canReuseSession(user.id(), Optional.empty(), "app")).isFalse();
    }

    @Test
    void sessionIsNotReusedAcrossTenantsOrWithoutAccess() {
        Application foreign = new Application(UUID.randomUUID(), UUID.randomUUID(), "foreign", "foreign", null,
                ClientType.PUBLIC, Protocol.OIDC, true, Set.of(), Set.of());
        applications.put(foreign.clientId(), foreign);
        Application ungranted = application("ungranted", true);
        applications.put(ungranted.clientId(), ungranted);
        User user = user("erin", true);
        grant(user, app);
        grant(user, foreign);

        assertThat(service.canReuseSession(user.id(), Optional.of("app"), "foreign")).isFalse();
        assertThat(service.canReuseSession(user.id(), Optional.of("app"), "ungranted")).isFalse();
    }

    @Test
    void tokenSubjectIsEmptyForADisabledUser() {
        User enabled = user("frank", true);
        User disabled = user("grace", false);
        grant(enabled, app);
        grant(disabled, app);

        assertThat(service.tokenSubject(enabled.id(), app.id())).hasValueSatisfying(subject ->
                assertThat(subject.permissions()).containsExactly("p"));
        assertThat(service.tokenSubject(disabled.id(), app.id())).isEmpty();
    }

    private Application application(String clientId, boolean sso) {
        return new Application(UUID.randomUUID(), tenantId, clientId, clientId, null,
                ClientType.PUBLIC, Protocol.OIDC, sso, Set.of(), Set.of());
    }

    private User user(String username, boolean enabled) {
        User user = new User(UUID.randomUUID(), tenantId, username, null, false, "hash:pw", enabled);
        users.put(user.id(), user);
        return user;
    }

    private void grant(User user, Application application) {
        access.add(user.id() + "/" + application.id());
    }

    private static AuthenticationResult rejected(SignInRejection reason) {
        return new AuthenticationResult.Rejected(reason);
    }

    private static final class CountingHasher implements PasswordHasher {

        int checks;

        @Override
        public String hash(String rawPassword) {
            return "hash:" + rawPassword;
        }

        @Override
        public boolean matches(String rawPassword, String hash) {
            checks++;
            return hash.equals("hash:" + rawPassword);
        }
    }
}
