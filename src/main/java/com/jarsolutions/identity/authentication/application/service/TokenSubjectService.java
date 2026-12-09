package com.jarsolutions.identity.authentication.application.service;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jarsolutions.identity.authentication.application.port.in.TokenSubjectQuery;
import com.jarsolutions.identity.authentication.domain.TokenSubject;
import com.jarsolutions.identity.directory.application.port.out.LoadAccessPort;
import com.jarsolutions.identity.directory.application.port.out.LoadUserPort;
import com.jarsolutions.identity.directory.domain.user.User;

/** Who a token is about. Moves to the issuance context in phase 06. */
@Service
@Transactional(readOnly = true)
class TokenSubjectService implements TokenSubjectQuery {

    private final LoadUserPort users;
    private final LoadAccessPort access;

    TokenSubjectService(LoadUserPort users, LoadAccessPort access) {
        this.users = users;
        this.access = access;
    }

    @Override
    public Optional<TokenSubject> tokenSubject(UUID userId, UUID applicationId) {
        return users.findById(userId)
                .filter(User::enabled)
                .filter(user -> access.hasAccess(user.id(), applicationId))
                .map(user -> new TokenSubject(
                        user.id(),
                        user.tenantId(),
                        user.username(),
                        user.email(),
                        user.emailVerified(),
                        access.permissionNames(user.id(), applicationId)));
    }
}
