package com.jarsolutions.identity.directory.application.service;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.jarsolutions.identity.common.application.port.out.PasswordHasher;
import com.jarsolutions.identity.directory.application.port.in.ChangeEmailCommand;
import com.jarsolutions.identity.directory.application.port.in.ManageAccessUseCase;
import com.jarsolutions.identity.directory.application.port.in.ManageUsersUseCase;
import com.jarsolutions.identity.directory.application.port.in.NewUserCommand;
import com.jarsolutions.identity.directory.application.port.in.NotFoundInTenantException;
import com.jarsolutions.identity.directory.application.port.in.SetPasswordCommand;
import com.jarsolutions.identity.directory.application.port.in.UserManagementQuery;
import com.jarsolutions.identity.directory.application.port.in.UserPage;
import com.jarsolutions.identity.directory.application.port.out.LoadAccessPort;
import com.jarsolutions.identity.directory.application.port.out.LoadApplicationPort;
import com.jarsolutions.identity.directory.application.port.out.LoadUserPort;
import com.jarsolutions.identity.directory.application.port.out.SaveAccessPort;
import com.jarsolutions.identity.directory.application.port.out.SaveUserPort;
import com.jarsolutions.identity.directory.domain.user.User;
import com.jarsolutions.identity.directory.domain.user.UserConflictException;

@Service
@Validated
class UserManagementService implements UserManagementQuery, ManageUsersUseCase, ManageAccessUseCase {

    private final LoadUserPort loadUsers;
    private final SaveUserPort saveUsers;
    private final LoadApplicationPort loadApplications;
    private final LoadAccessPort loadAccess;
    private final SaveAccessPort saveAccess;
    private final PasswordHasher passwords;

    UserManagementService(LoadUserPort loadUsers, SaveUserPort saveUsers, LoadApplicationPort loadApplications,
            LoadAccessPort loadAccess, SaveAccessPort saveAccess, PasswordHasher passwords) {
        this.loadUsers = loadUsers;
        this.saveUsers = saveUsers;
        this.loadApplications = loadApplications;
        this.loadAccess = loadAccess;
        this.saveAccess = saveAccess;
        this.passwords = passwords;
    }

    @Override
    @Transactional(readOnly = true)
    public UserPage page(UUID tenantId, int page) {
        int current = Math.max(page, 0);
        long total = loadUsers.countByTenantId(tenantId);
        int totalPages = (int) Math.max(1, (total + PAGE_SIZE - 1) / PAGE_SIZE);
        return new UserPage(loadUsers.findPageByTenantId(tenantId, current, PAGE_SIZE), current, totalPages, total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> find(UUID tenantId, UUID userId) {
        return loadUsers.findById(userId).filter(user -> user.tenantId().equals(tenantId));
    }

    @Override
    @Transactional(readOnly = true)
    public long count(UUID tenantId) {
        return loadUsers.countByTenantId(tenantId);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> grantedApplicationIds(UUID tenantId, UUID userId) {
        return loadAccess.grantedApplicationIds(require(tenantId, userId).id());
    }

    @Override
    @Transactional
    public User create(UUID tenantId, NewUserCommand command) {
        // Checked first so both conflicts are reported at once in the usual case
        boolean usernameTaken = loadUsers.findByTenantIdAndUsername(tenantId, command.username()).isPresent();
        boolean emailTaken = command.email() != null
                && loadUsers.findByTenantIdAndEmail(tenantId, command.email()).isPresent();
        if (usernameTaken || emailTaken) {
            throw new UserConflictException(usernameTaken, emailTaken);
        }
        // The unique constraints still decide when two administrators race
        return saveUsers.create(User.create(tenantId, command.username(), command.email(),
                passwords.hash(command.password())));
    }

    @Override
    @Transactional
    public User changeEmail(UUID tenantId, UUID userId, ChangeEmailCommand command) {
        User user = require(tenantId, userId);
        boolean emailTaken = command.email() != null && loadUsers.findByTenantIdAndEmail(tenantId, command.email())
                .filter(other -> !other.id().equals(userId))
                .isPresent();
        if (emailTaken) {
            throw new UserConflictException(false, true);
        }
        return saveUsers.update(user.withEmail(command.email()));
    }

    @Override
    @Transactional
    public User setEnabled(UUID tenantId, UUID userId, boolean enabled) {
        return saveUsers.update(require(tenantId, userId).withEnabled(enabled));
    }

    @Override
    @Transactional
    public void setPassword(UUID tenantId, UUID userId, SetPasswordCommand command) {
        saveUsers.update(require(tenantId, userId).withPasswordHash(passwords.hash(command.password())));
    }

    @Override
    @Transactional
    public void grant(UUID tenantId, UUID userId, UUID applicationId) {
        requireApplication(tenantId, applicationId);
        saveAccess.grant(tenantId, require(tenantId, userId).id(), applicationId);
    }

    @Override
    @Transactional
    public void revoke(UUID tenantId, UUID userId, UUID applicationId) {
        requireApplication(tenantId, applicationId);
        saveAccess.revoke(require(tenantId, userId).id(), applicationId);
    }

    private User require(UUID tenantId, UUID userId) {
        return find(tenantId, userId).orElseThrow(() -> new NotFoundInTenantException("user", userId));
    }

    private void requireApplication(UUID tenantId, UUID applicationId) {
        loadApplications.findById(applicationId)
                .filter(application -> application.tenantId().equals(tenantId))
                .orElseThrow(() -> new NotFoundInTenantException("application", applicationId));
    }
}
