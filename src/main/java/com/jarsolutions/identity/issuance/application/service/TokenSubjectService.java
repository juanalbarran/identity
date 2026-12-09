package com.jarsolutions.identity.issuance.application.service;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jarsolutions.identity.issuance.application.port.in.TokenSubjectQuery;
import com.jarsolutions.identity.issuance.application.port.out.LoadTokenUserPort;
import com.jarsolutions.identity.issuance.domain.token.TokenSubject;
import com.jarsolutions.identity.issuance.domain.token.TokenUser;

@Service
@Transactional(readOnly = true)
class TokenSubjectService implements TokenSubjectQuery {

    private final LoadTokenUserPort users;

    TokenSubjectService(LoadTokenUserPort users) {
        this.users = users;
    }

    @Override
    public Optional<TokenSubject> tokenSubject(UUID userId, UUID applicationId) {
        return users.findById(userId)
                .filter(TokenUser::enabled)
                .filter(user -> users.hasAccess(user.id(), applicationId))
                .map(user -> new TokenSubject(
                        user.id(),
                        user.tenantId(),
                        user.username(),
                        user.email(),
                        user.emailVerified(),
                        users.permissionNames(user.id(), applicationId)));
    }
}
