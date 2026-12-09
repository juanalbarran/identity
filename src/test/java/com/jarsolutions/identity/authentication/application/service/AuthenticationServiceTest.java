package com.jarsolutions.identity.authentication.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.jarsolutions.identity.authentication.application.port.out.LoadUserAccountPort;
import com.jarsolutions.identity.authentication.domain.AuthenticationResult;
import com.jarsolutions.identity.authentication.domain.SignInApplication;
import com.jarsolutions.identity.authentication.domain.SignInRejection;
import com.jarsolutions.identity.authentication.domain.UserAccount;
import com.jarsolutions.identity.common.application.port.out.PasswordHasher;

/** The sign-in rules, with the ports replaced by in-memory stubs. */
class AuthenticationServiceTest {

    private final UUID tenantId = UUID.randomUUID();
    private final Map<String, SignInApplication> applications = new HashMap<>();
    private final SignInApplication app = application("app", true);
    private final Map<UUID, UserAccount> users = new HashMap<>();
    private final Set<String> access = new HashSet<>();
    private final Set<UUID> disabled = new HashSet<>();
    private final CountingHasher hasher = new CountingHasher();

    private final AuthenticationService service = new AuthenticationService(
            clientId -> Optional.ofNullable(applications.get(clientId)),
            new LoadUserAccountPort() {
                @Override
                public Optional<UserAccount> findById(UUID id) {
                    return Optional.ofNullable(users.get(id));
                }

                @Override
                public Optional<UserAccount> findByTenantIdAndUsername(UUID tenant, String username) {
                    return users.values().stream()
                            .filter(u -> u.tenantId().equals(tenant) && u.username().equals(username))
                            .findFirst();
                }

                @Override
                public Optional<SignInRejection> refusal(UUID userId, UUID applicationId) {
                    if (disabled.contains(userId)) {
                        return Optional.of(SignInRejection.DISABLED);
                    }
                    return access.contains(userId + "/" + applicationId)
                            ? Optional.empty()
                            : Optional.of(SignInRejection.NO_ACCESS);
                }
            },
            hasher);

    @Test
    void authenticatesAUserWithAccess() {
        UserAccount user = user("alice", true);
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
        SignInApplication otherSso = application("other-sso", true);
        SignInApplication noSso = application("no-sso", false);
        UserAccount user = user("dave", true);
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
        SignInApplication foreign = new SignInApplication(UUID.randomUUID(), UUID.randomUUID(), "foreign", true);
        applications.put("foreign", foreign);
        SignInApplication ungranted = application("ungranted", true);
        UserAccount user = user("erin", true);
        grant(user, app);
        grant(user, foreign);

        assertThat(service.canReuseSession(user.id(), Optional.of("app"), "foreign")).isFalse();
        assertThat(service.canReuseSession(user.id(), Optional.of("app"), "ungranted")).isFalse();
    }

    /** An application of the test tenant, registered under its client id. */
    private SignInApplication application(String clientId, boolean sso) {
        SignInApplication application = new SignInApplication(UUID.randomUUID(), tenantId, clientId, sso);
        applications.put(clientId, application);
        return application;
    }

    private UserAccount user(String username, boolean enabled) {
        UserAccount user = new UserAccount(UUID.randomUUID(), tenantId, username, "hash:pw");
        users.put(user.id(), user);
        if (!enabled) {
            disabled.add(user.id());
        }
        return user;
    }

    private void grant(UserAccount user, SignInApplication application) {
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
