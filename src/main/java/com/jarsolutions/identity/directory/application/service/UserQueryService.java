package com.jarsolutions.identity.directory.application.service;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jarsolutions.identity.directory.application.port.in.UserQuery;
import com.jarsolutions.identity.directory.application.port.in.UserView;
import com.jarsolutions.identity.directory.application.port.out.LoadUserPort;
import com.jarsolutions.identity.directory.domain.user.User;

@Service
@Transactional(readOnly = true)
class UserQueryService implements UserQuery {

    private final LoadUserPort users;

    UserQueryService(LoadUserPort users) {
        this.users = users;
    }

    @Override
    public Optional<UserView> findById(UUID id) {
        return users.findById(id).map(UserQueryService::view);
    }

    @Override
    public Optional<UserView> findByTenantIdAndUsername(UUID tenantId, String username) {
        return users.findByTenantIdAndUsername(tenantId, username).map(UserQueryService::view);
    }

    private static UserView view(User user) {
        return new UserView(
                user.id(),
                user.tenantId(),
                user.username(),
                user.email(),
                user.emailVerified(),
                user.passwordHash(),
                user.enabled());
    }
}
