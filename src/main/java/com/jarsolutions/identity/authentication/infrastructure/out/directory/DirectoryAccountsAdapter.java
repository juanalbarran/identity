package com.jarsolutions.identity.authentication.infrastructure.out.directory;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.jarsolutions.identity.authentication.application.port.out.LoadAdministratorAccountPort;
import com.jarsolutions.identity.authentication.application.port.out.LoadSignInApplicationPort;
import com.jarsolutions.identity.authentication.application.port.out.LoadUserAccountPort;
import com.jarsolutions.identity.authentication.domain.AdministratorAccount;
import com.jarsolutions.identity.authentication.domain.SignInApplication;
import com.jarsolutions.identity.authentication.domain.UserAccount;
import com.jarsolutions.identity.directory.application.port.in.AccessQuery;
import com.jarsolutions.identity.directory.application.port.in.AdministratorView;
import com.jarsolutions.identity.directory.application.port.in.ApplicationQuery;
import com.jarsolutions.identity.directory.application.port.in.ApplicationView;
import com.jarsolutions.identity.directory.application.port.in.TenantAdministratorQuery;
import com.jarsolutions.identity.directory.application.port.in.UserQuery;
import com.jarsolutions.identity.directory.application.port.in.UserView;

/** Reads what sign-in needs from the directory, and translates it into sign-in's own types. */
@Component
class DirectoryAccountsAdapter
        implements LoadSignInApplicationPort, LoadUserAccountPort, LoadAdministratorAccountPort {

    private final ApplicationQuery applications;
    private final UserQuery users;
    private final AccessQuery access;
    private final TenantAdministratorQuery administrators;

    DirectoryAccountsAdapter(ApplicationQuery applications, UserQuery users, AccessQuery access,
            TenantAdministratorQuery administrators) {
        this.applications = applications;
        this.users = users;
        this.access = access;
        this.administrators = administrators;
    }

    @Override
    public Optional<SignInApplication> findByClientId(String clientId) {
        return applications.findByClientId(clientId).map(DirectoryAccountsAdapter::application);
    }

    @Override
    public Optional<UserAccount> findById(UUID id) {
        return users.findById(id).map(DirectoryAccountsAdapter::user);
    }

    @Override
    public Optional<UserAccount> findByTenantIdAndUsername(UUID tenantId, String username) {
        return users.findByTenantIdAndUsername(tenantId, username).map(DirectoryAccountsAdapter::user);
    }

    @Override
    public boolean hasAccess(UUID userId, UUID applicationId) {
        return access.hasAccess(userId, applicationId);
    }

    @Override
    public Optional<AdministratorAccount> findByUsername(String username) {
        return administrators.findByUsername(username).map(DirectoryAccountsAdapter::administrator);
    }

    private static SignInApplication application(ApplicationView application) {
        return new SignInApplication(application.id(), application.tenantId(), application.name(),
                application.ssoEnabled());
    }

    private static UserAccount user(UserView user) {
        return new UserAccount(user.id(), user.tenantId(), user.username(), user.passwordHash(), user.enabled());
    }

    private static AdministratorAccount administrator(AdministratorView administrator) {
        return new AdministratorAccount(administrator.id(), administrator.tenantId(), administrator.tenantName(),
                administrator.username(), administrator.passwordHash(), administrator.enabled());
    }
}
