package com.jarsolutions.identity.directory.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.jarsolutions.identity.directory.application.port.in.ChangeEmailCommand;
import com.jarsolutions.identity.directory.application.port.in.NewUserCommand;
import com.jarsolutions.identity.directory.application.port.in.NotFoundInTenantException;
import com.jarsolutions.identity.directory.application.port.in.SetPasswordCommand;
import com.jarsolutions.identity.directory.application.port.in.UserManagementQuery;
import com.jarsolutions.identity.directory.application.port.in.UserPage;
import com.jarsolutions.identity.directory.domain.application.Application;
import com.jarsolutions.identity.directory.domain.application.ClientType;
import com.jarsolutions.identity.directory.domain.application.Protocol;
import com.jarsolutions.identity.directory.domain.user.User;
import com.jarsolutions.identity.directory.domain.user.UserConflictException;

/** The user and access management rules, with the ports replaced by an in-memory directory. */
class UserManagementServiceTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final UUID OTHER_TENANT = UUID.randomUUID();
    private static final String PASSWORD = "a long enough password";

    private final InMemoryDirectory directory = new InMemoryDirectory();
    private final UserManagementService service = new UserManagementService(directory.users, directory.users,
            directory.applications, directory.access, directory.access, new FakePasswordHasher());

    @Test
    void aNewUserIsEnabledNormalizedAndHasAHashedPassword() {
        User user = service.create(TENANT, new NewUserCommand(" Alice ", " Alice@Example.COM ", PASSWORD));

        User stored = directory.users.findById(user.id()).orElseThrow();
        assertThat(stored.tenantId()).isEqualTo(TENANT);
        assertThat(stored.username()).isEqualTo("alice");
        assertThat(stored.email()).isEqualTo("alice@example.com");
        assertThat(stored.emailVerified()).isFalse();
        assertThat(stored.enabled()).isTrue();
        assertThat(stored.passwordHash()).isEqualTo("hashed:" + PASSWORD);
    }

    @Test
    void aBlankEmailMeansNone() {
        assertThat(service.create(TENANT, new NewUserCommand("bob", "  ", PASSWORD)).email()).isNull();
    }

    @Test
    void aTakenUsernameAndEmailAreReportedTogether() {
        service.create(TENANT, new NewUserCommand("alice", "alice@example.com", PASSWORD));

        assertThatThrownBy(() -> service.create(TENANT, new NewUserCommand("alice", "alice@example.com", PASSWORD)))
                .isInstanceOfSatisfying(UserConflictException.class, e -> {
                    assertThat(e.usernameTaken()).isTrue();
                    assertThat(e.emailTaken()).isTrue();
                });
    }

    @Test
    void usernamesAreUniqueOnlyWithinATenant() {
        service.create(TENANT, new NewUserCommand("alice", null, PASSWORD));

        assertThat(service.create(OTHER_TENANT, new NewUserCommand("alice", null, PASSWORD)).tenantId())
                .isEqualTo(OTHER_TENANT);
    }

    @Test
    void changingTheEmailChecksItIsFreeAndKeepsTheUsersOwn() {
        User alice = service.create(TENANT, new NewUserCommand("alice", "alice@example.com", PASSWORD));
        service.create(TENANT, new NewUserCommand("bob", "bob@example.com", PASSWORD));

        assertThat(service.changeEmail(TENANT, alice.id(), new ChangeEmailCommand("ALICE@example.com")).email())
                .isEqualTo("alice@example.com");
        assertThatThrownBy(() -> service.changeEmail(TENANT, alice.id(), new ChangeEmailCommand("bob@example.com")))
                .isInstanceOfSatisfying(UserConflictException.class, e -> assertThat(e.emailTaken()).isTrue());
        assertThat(service.changeEmail(TENANT, alice.id(), new ChangeEmailCommand("")).email()).isNull();
    }

    @Test
    void disablingKeepsTheGrantsAndSettingThePasswordReplacesTheHash() {
        User alice = service.create(TENANT, new NewUserCommand("alice", null, PASSWORD));
        Application application = application(TENANT);
        service.grant(TENANT, alice.id(), application.id());

        assertThat(service.setEnabled(TENANT, alice.id(), false).enabled()).isFalse();
        assertThat(directory.access.hasAccess(alice.id(), application.id())).isTrue();
        assertThat(service.setEnabled(TENANT, alice.id(), true).enabled()).isTrue();

        service.setPassword(TENANT, alice.id(), new SetPasswordCommand("another long password"));
        assertThat(directory.users.findById(alice.id()).orElseThrow().passwordHash())
                .isEqualTo("hashed:another long password");
    }

    @Test
    void grantingTwiceAndRevokingWithoutAGrantChangeNothing() {
        User alice = service.create(TENANT, new NewUserCommand("alice", null, PASSWORD));
        Application first = application(TENANT);
        Application second = application(TENANT);

        service.grant(TENANT, alice.id(), first.id());
        service.grant(TENANT, alice.id(), first.id());
        service.revoke(TENANT, alice.id(), second.id());

        assertThat(service.grantedApplicationIds(TENANT, alice.id())).containsExactly(first.id());
    }

    @Test
    void revokingRemovesTheAccessAndTheUsersPermissions() {
        User alice = service.create(TENANT, new NewUserCommand("alice", null, PASSWORD));
        Application application = application(TENANT);
        service.grant(TENANT, alice.id(), application.id());
        directory.addPermissions(alice.id(), application.id(), "notes:read");

        service.revoke(TENANT, alice.id(), application.id());

        assertThat(service.grantedApplicationIds(TENANT, alice.id())).isEmpty();
        assertThat(directory.access.permissionNames(alice.id(), application.id())).isEmpty();
    }

    @Test
    void aUserOrApplicationOfAnotherTenantIsNotFound() {
        User mine = service.create(TENANT, new NewUserCommand("mine", null, PASSWORD));
        User foreign = service.create(OTHER_TENANT, new NewUserCommand("foreign", null, PASSWORD));
        Application foreignApplication = application(OTHER_TENANT);

        assertThat(service.find(TENANT, foreign.id())).isEmpty();
        assertThatThrownBy(() -> service.setEnabled(TENANT, foreign.id(), false))
                .isInstanceOf(NotFoundInTenantException.class);
        assertThatThrownBy(() -> service.setPassword(TENANT, foreign.id(), new SetPasswordCommand(PASSWORD)))
                .isInstanceOf(NotFoundInTenantException.class);
        assertThatThrownBy(() -> service.changeEmail(TENANT, foreign.id(), new ChangeEmailCommand(null)))
                .isInstanceOf(NotFoundInTenantException.class);
        assertThatThrownBy(() -> service.grantedApplicationIds(TENANT, foreign.id()))
                .isInstanceOf(NotFoundInTenantException.class);
        assertThatThrownBy(() -> service.grant(TENANT, mine.id(), foreignApplication.id()))
                .isInstanceOf(NotFoundInTenantException.class);
        assertThatThrownBy(() -> service.revoke(TENANT, mine.id(), foreignApplication.id()))
                .isInstanceOf(NotFoundInTenantException.class);
        assertThat(directory.users.findById(foreign.id()).orElseThrow().enabled()).isTrue();
    }

    @Test
    void usersArePagedInUsernameOrder() {
        for (int i = UserManagementQuery.PAGE_SIZE; i >= 0; i--) {
            service.create(TENANT, new NewUserCommand("user-%03d".formatted(i), null, PASSWORD));
        }

        UserPage first = service.page(TENANT, 0);
        UserPage second = service.page(TENANT, 1);

        assertThat(first.totalUsers()).isEqualTo(UserManagementQuery.PAGE_SIZE + 1);
        assertThat(first.totalPages()).isEqualTo(2);
        assertThat(first.users()).hasSize(UserManagementQuery.PAGE_SIZE);
        assertThat(first.users().getFirst().username()).isEqualTo("user-000");
        assertThat(first.hasPrevious()).isFalse();
        assertThat(first.hasNext()).isTrue();
        assertThat(second.users()).extracting(User::username).containsExactly("user-050");
        assertThat(second.hasNext()).isFalse();
        assertThat(service.page(OTHER_TENANT, 0).totalPages()).isEqualTo(1);
        assertThat(service.page(TENANT, -3).page()).isZero();
    }

    private Application application(UUID tenantId) {
        return directory.add(new Application(UUID.randomUUID(), tenantId, "App " + UUID.randomUUID(),
                "client-" + UUID.randomUUID(), null, ClientType.PUBLIC, Protocol.OIDC, false,
                Set.of("https://app.example.com/callback"), Set.of()));
    }
}
