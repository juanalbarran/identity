package com.jarsolutions.identity.issuance.infrastructure.out.directory;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.jarsolutions.identity.directory.application.port.in.AccessQuery;
import com.jarsolutions.identity.directory.application.port.in.AccessStatus;
import com.jarsolutions.identity.directory.application.port.in.UserQuery;
import com.jarsolutions.identity.directory.application.port.in.UserView;
import com.jarsolutions.identity.issuance.application.port.out.LoadTokenUserPort;
import com.jarsolutions.identity.issuance.domain.token.TokenUser;

/** Reads the directory's users, access and permissions for the claims of a token. */
@Component
class DirectoryTokenUsersAdapter implements LoadTokenUserPort {

    private final UserQuery users;
    private final AccessQuery access;

    DirectoryTokenUsersAdapter(UserQuery users, AccessQuery access) {
        this.users = users;
        this.access = access;
    }

    @Override
    public Optional<TokenUser> findById(UUID id) {
        return users.findById(id).map(DirectoryTokenUsersAdapter::user);
    }

    @Override
    public boolean mayUse(UUID userId, UUID applicationId) {
        return access.accessStatus(userId, applicationId) == AccessStatus.ALLOWED;
    }

    @Override
    public Set<String> permissionNames(UUID userId, UUID applicationId) {
        return access.permissionNames(userId, applicationId);
    }

    private static TokenUser user(UserView user) {
        return new TokenUser(user.id(), user.tenantId(), user.username(), user.email(), user.emailVerified());
    }
}
