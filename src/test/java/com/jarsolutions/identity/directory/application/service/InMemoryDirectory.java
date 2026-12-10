package com.jarsolutions.identity.directory.application.service;

import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.jarsolutions.identity.directory.application.port.out.LoadAccessPort;
import com.jarsolutions.identity.directory.application.port.out.LoadApplicationPort;
import com.jarsolutions.identity.directory.application.port.out.LoadUserPort;
import com.jarsolutions.identity.directory.application.port.out.SaveAccessPort;
import com.jarsolutions.identity.directory.application.port.out.SaveApplicationPort;
import com.jarsolutions.identity.directory.application.port.out.SaveUserPort;
import com.jarsolutions.identity.directory.domain.application.Application;
import com.jarsolutions.identity.directory.domain.application.ApplicationConflictException;
import com.jarsolutions.identity.directory.domain.user.User;
import com.jarsolutions.identity.directory.domain.user.UserConflictException;

/**
 * The directory's application, user and access ports over maps, with the database's
 * unique constraints and tenant checks, for service tests. The ports of each kind are
 * in their own object, because some share method names.
 */
class InMemoryDirectory {

    final Applications applications = new Applications();
    final Users users = new Users();
    final Access access = new Access();

    private final Map<UUID, Application> applicationRows = new LinkedHashMap<>();
    private final Map<UUID, User> userRows = new LinkedHashMap<>();
    /** "userId/applicationId" of every grant. */
    private final Set<String> grants = new HashSet<>();
    /** Permission names by "userId/applicationId". */
    private final Map<String, Set<String>> permissions = new LinkedHashMap<>();

    /** Stores the application as it is, keeping its id. */
    Application add(Application application) {
        applicationRows.put(application.id(), application);
        return application;
    }

    /** Stores the user as they are, keeping their id. */
    User add(User user) {
        userRows.put(user.id(), user);
        return user;
    }

    void addPermissions(UUID userId, UUID applicationId, String... names) {
        permissions.put(key(userId, applicationId), Set.of(names));
    }

    private static String key(UUID userId, UUID applicationId) {
        return userId + "/" + applicationId;
    }

    class Applications implements LoadApplicationPort, SaveApplicationPort {

        @Override
        public Optional<Application> findById(UUID id) {
            return Optional.ofNullable(applicationRows.get(id));
        }

        @Override
        public Optional<Application> findByClientId(String clientId) {
            return applicationRows.values().stream().filter(a -> a.clientId().equals(clientId)).findFirst();
        }

        @Override
        public Optional<Application> findByTenantIdAndName(UUID tenantId, String name) {
            return applicationRows.values().stream()
                    .filter(a -> a.tenantId().equals(tenantId) && a.name().equals(name))
                    .findFirst();
        }

        @Override
        public List<Application> findAllByTenantId(UUID tenantId) {
            return applicationRows.values().stream()
                    .filter(a -> a.tenantId().equals(tenantId))
                    .sorted(Comparator.comparing(Application::name))
                    .toList();
        }

        @Override
        public long countByTenantId(UUID tenantId) {
            return findAllByTenantId(tenantId).size();
        }

        @Override
        public Application create(Application application) {
            boolean nameTaken = findByTenantIdAndName(application.tenantId(), application.name()).isPresent();
            boolean clientIdTaken = findByClientId(application.clientId()).isPresent();
            if (nameTaken || clientIdTaken) {
                throw new ApplicationConflictException(nameTaken, clientIdTaken);
            }
            return add(new Application(UUID.randomUUID(), application.tenantId(), application.name(),
                    application.clientId(), application.clientSecretHash(), application.clientType(),
                    application.protocol(), application.ssoEnabled(), application.redirectUris(),
                    application.postLogoutRedirectUris()));
        }

        @Override
        public Application update(Application application) {
            boolean nameTaken = findByTenantIdAndName(application.tenantId(), application.name())
                    .filter(other -> !other.id().equals(application.id()))
                    .isPresent();
            if (nameTaken) {
                throw new ApplicationConflictException(true, false);
            }
            return add(application);
        }
    }

    class Users implements LoadUserPort, SaveUserPort {

        @Override
        public Optional<User> findById(UUID id) {
            return Optional.ofNullable(userRows.get(id));
        }

        @Override
        public Optional<User> findByTenantIdAndUsername(UUID tenantId, String username) {
            return userRows.values().stream()
                    .filter(u -> u.tenantId().equals(tenantId) && u.username().equals(username))
                    .findFirst();
        }

        @Override
        public Optional<User> findByTenantIdAndEmail(UUID tenantId, String email) {
            return userRows.values().stream()
                    .filter(u -> u.tenantId().equals(tenantId) && email.equals(u.email()))
                    .findFirst();
        }

        @Override
        public List<User> findPageByTenantId(UUID tenantId, int page, int size) {
            return userRows.values().stream()
                    .filter(u -> u.tenantId().equals(tenantId))
                    .sorted(Comparator.comparing(User::username))
                    .skip((long) page * size)
                    .limit(size)
                    .toList();
        }

        @Override
        public long countByTenantId(UUID tenantId) {
            return userRows.values().stream().filter(u -> u.tenantId().equals(tenantId)).count();
        }

        @Override
        public User create(User user) {
            boolean usernameTaken = findByTenantIdAndUsername(user.tenantId(), user.username()).isPresent();
            boolean emailTaken = user.email() != null
                    && findByTenantIdAndEmail(user.tenantId(), user.email()).isPresent();
            if (usernameTaken || emailTaken) {
                throw new UserConflictException(usernameTaken, emailTaken);
            }
            return add(new User(UUID.randomUUID(), user.tenantId(), user.username(), user.email(),
                    user.emailVerified(), user.passwordHash(), user.enabled()));
        }

        @Override
        public User update(User user) {
            boolean emailTaken = user.email() != null && findByTenantIdAndEmail(user.tenantId(), user.email())
                    .filter(other -> !other.id().equals(user.id()))
                    .isPresent();
            if (emailTaken) {
                throw new UserConflictException(false, true);
            }
            return add(user);
        }
    }

    class Access implements LoadAccessPort, SaveAccessPort {

        @Override
        public boolean hasAccess(UUID userId, UUID applicationId) {
            return grants.contains(key(userId, applicationId));
        }

        @Override
        public Set<String> permissionNames(UUID userId, UUID applicationId) {
            return permissions.getOrDefault(key(userId, applicationId), Set.of());
        }

        @Override
        public Set<UUID> grantedApplicationIds(UUID userId) {
            return grants.stream()
                    .filter(grant -> grant.startsWith(userId + "/"))
                    .map(grant -> UUID.fromString(grant.substring(grant.indexOf('/') + 1)))
                    .collect(Collectors.toSet());
        }

        /** Refuses a user or an application of another tenant, as the foreign keys do. */
        @Override
        public void grant(UUID tenantId, UUID userId, UUID applicationId) {
            if (!userRows.get(userId).tenantId().equals(tenantId)
                    || !applicationRows.get(applicationId).tenantId().equals(tenantId)) {
                throw new IllegalArgumentException("The user and the application must belong to the tenant");
            }
            grants.add(key(userId, applicationId));
        }

        /** Removes the user's permissions in the application too, as revoking removes their roles. */
        @Override
        public void revoke(UUID userId, UUID applicationId) {
            grants.remove(key(userId, applicationId));
            permissions.remove(key(userId, applicationId));
        }
    }
}
