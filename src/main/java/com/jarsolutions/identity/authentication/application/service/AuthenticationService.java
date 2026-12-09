package com.jarsolutions.identity.authentication.application.service;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jarsolutions.identity.directory.application.port.out.LoadAccessPort;
import com.jarsolutions.identity.directory.application.port.out.LoadApplicationPort;
import com.jarsolutions.identity.directory.domain.application.Application;
import com.jarsolutions.identity.authentication.application.port.in.AuthenticateUserUseCase;
import com.jarsolutions.identity.authentication.application.port.in.SignInSessionQuery;
import com.jarsolutions.identity.authentication.application.port.in.TokenSubjectQuery;
import com.jarsolutions.identity.authentication.domain.AuthenticatedUser;
import com.jarsolutions.identity.authentication.domain.AuthenticationResult;
import com.jarsolutions.identity.authentication.domain.SignInRejection;
import com.jarsolutions.identity.authentication.domain.TokenSubject;
import com.jarsolutions.identity.common.application.port.out.PasswordHasher;
import com.jarsolutions.identity.directory.application.port.out.LoadUserPort;
import com.jarsolutions.identity.directory.domain.user.User;

@Service
@Transactional(readOnly = true)
class AuthenticationService implements AuthenticateUserUseCase, SignInSessionQuery, TokenSubjectQuery {

    private final LoadApplicationPort applications;
    private final LoadUserPort users;
    private final LoadAccessPort access;
    private final PasswordHasher passwords;
    /** Checked against when the user does not exist, so both cases take the same time. */
    private final String unknownUserHash;

    AuthenticationService(
            LoadApplicationPort applications, LoadUserPort users, LoadAccessPort access, PasswordHasher passwords) {
        this.applications = applications;
        this.users = users;
        this.access = access;
        this.passwords = passwords;
        this.unknownUserHash = passwords.hash(UUID.randomUUID().toString());
    }

    @Override
    public AuthenticationResult authenticate(String clientId, String username, String password) {
        Optional<Application> application = Optional.ofNullable(clientId).flatMap(applications::findByClientId);
        if (application.isEmpty()) {
            return new AuthenticationResult.Rejected(SignInRejection.UNKNOWN_CLIENT);
        }
        Application app = application.get();
        String normalized = username == null ? "" : username.strip().toLowerCase(Locale.ROOT);
        String raw = password == null ? "" : password;

        Optional<User> found = users.findByTenantIdAndUsername(app.tenantId(), normalized);
        boolean passwordMatches = passwords.matches(raw, found.map(User::passwordHash).orElse(unknownUserHash));
        if (found.isEmpty() || !passwordMatches) {
            return new AuthenticationResult.Rejected(SignInRejection.BAD_CREDENTIALS);
        }
        User user = found.get();
        if (!user.enabled()) {
            return new AuthenticationResult.Rejected(SignInRejection.DISABLED);
        }
        if (!access.hasAccess(user.id(), app.id())) {
            return new AuthenticationResult.Rejected(SignInRejection.NO_ACCESS);
        }
        return new AuthenticationResult.Authenticated(new AuthenticatedUser(user.id(), user.tenantId(), user.username()));
    }

    @Override
    public boolean canReuseSession(UUID userId, Optional<String> signedInForClientId, String requestedClientId) {
        Optional<Application> requested = applications.findByClientId(requestedClientId);
        Optional<Application> signedInFor = signedInForClientId.flatMap(applications::findByClientId);
        Optional<User> user = users.findById(userId);
        if (requested.isEmpty() || signedInFor.isEmpty() || user.isEmpty()) {
            return false;
        }
        Application target = requested.get();
        Application origin = signedInFor.get();
        if (!user.get().enabled()
                || !user.get().tenantId().equals(target.tenantId())
                || !access.hasAccess(userId, target.id())) {
            return false;
        }
        return target.id().equals(origin.id()) || (target.ssoEnabled() && origin.ssoEnabled());
    }

    @Override
    public Optional<String> applicationName(String clientId) {
        return Optional.ofNullable(clientId).flatMap(applications::findByClientId).map(Application::name);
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
