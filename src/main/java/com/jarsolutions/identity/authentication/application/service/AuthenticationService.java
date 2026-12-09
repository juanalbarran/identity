package com.jarsolutions.identity.authentication.application.service;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jarsolutions.identity.authentication.application.port.in.AuthenticateUserUseCase;
import com.jarsolutions.identity.authentication.application.port.in.SignInSessionQuery;
import com.jarsolutions.identity.authentication.application.port.out.LoadSignInApplicationPort;
import com.jarsolutions.identity.authentication.application.port.out.LoadUserAccountPort;
import com.jarsolutions.identity.authentication.domain.AuthenticatedUser;
import com.jarsolutions.identity.authentication.domain.AuthenticationResult;
import com.jarsolutions.identity.authentication.domain.SignInApplication;
import com.jarsolutions.identity.authentication.domain.SignInRejection;
import com.jarsolutions.identity.authentication.domain.UserAccount;
import com.jarsolutions.identity.authentication.domain.UserSession;
import com.jarsolutions.identity.common.application.port.out.PasswordHasher;

@Service
@Transactional(readOnly = true)
class AuthenticationService implements AuthenticateUserUseCase, SignInSessionQuery {

    private final LoadSignInApplicationPort applications;
    private final LoadUserAccountPort users;
    private final PasswordHasher passwords;
    /** Checked against when the user does not exist, so both cases take the same time. */
    private final String unknownUserHash;

    AuthenticationService(LoadSignInApplicationPort applications, LoadUserAccountPort users, PasswordHasher passwords) {
        this.applications = applications;
        this.users = users;
        this.passwords = passwords;
        this.unknownUserHash = passwords.hash(UUID.randomUUID().toString());
    }

    @Override
    public AuthenticationResult authenticate(String clientId, String username, String password) {
        Optional<SignInApplication> application = Optional.ofNullable(clientId).flatMap(applications::findByClientId);
        if (application.isEmpty()) {
            return new AuthenticationResult.Rejected(SignInRejection.UNKNOWN_CLIENT);
        }
        SignInApplication app = application.get();
        String normalized = username == null ? "" : username.strip().toLowerCase(Locale.ROOT);
        String raw = password == null ? "" : password;

        Optional<UserAccount> found = users.findByTenantIdAndUsername(app.tenantId(), normalized);
        boolean passwordMatches = passwords.matches(raw, found.map(UserAccount::passwordHash).orElse(unknownUserHash));
        if (found.isEmpty() || !passwordMatches) {
            return new AuthenticationResult.Rejected(SignInRejection.BAD_CREDENTIALS);
        }
        UserAccount user = found.get();
        Optional<SignInRejection> refusal = users.refusal(user.id(), app.id());
        if (refusal.isPresent()) {
            return new AuthenticationResult.Rejected(refusal.get());
        }
        return new AuthenticationResult.Authenticated(new AuthenticatedUser(user.id(), user.tenantId(), user.username()));
    }

    @Override
    public boolean canReuseSession(UUID userId, Optional<String> signedInForClientId, String requestedClientId) {
        Optional<SignInApplication> requested = applications.findByClientId(requestedClientId);
        Optional<SignInApplication> signedInFor = signedInForClientId.flatMap(applications::findByClientId);
        Optional<UserAccount> user = users.findById(userId);
        if (requested.isEmpty() || signedInFor.isEmpty() || user.isEmpty()) {
            return false;
        }
        UserSession session = new UserSession(user.get(), signedInFor.get());
        return session.mayBeReusedFor(requested.get()) && users.refusal(userId, requested.get().id()).isEmpty();
    }

    @Override
    public Optional<String> applicationName(String clientId) {
        return Optional.ofNullable(clientId).flatMap(applications::findByClientId).map(SignInApplication::name);
    }
}
