package com.jarsolutions.identity.directory.application.service;

import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jarsolutions.identity.directory.application.port.in.AccessQuery;
import com.jarsolutions.identity.directory.application.port.in.AccessStatus;
import com.jarsolutions.identity.directory.application.port.out.LoadAccessPort;
import com.jarsolutions.identity.directory.application.port.out.LoadUserPort;

@Service
@Transactional(readOnly = true)
class AccessQueryService implements AccessQuery {

    private final LoadUserPort users;
    private final LoadAccessPort access;

    AccessQueryService(LoadUserPort users, LoadAccessPort access) {
        this.users = users;
        this.access = access;
    }

    @Override
    public AccessStatus accessStatus(UUID userId, UUID applicationId) {
        return users.findById(userId)
                .map(user -> switch (user.accessTo(access.hasAccess(userId, applicationId))) {
                    case ALLOWED -> AccessStatus.ALLOWED;
                    case USER_DISABLED -> AccessStatus.USER_DISABLED;
                    case NOT_GRANTED -> AccessStatus.NOT_GRANTED;
                })
                .orElse(AccessStatus.UNKNOWN_USER);
    }

    @Override
    public Set<String> permissionNames(UUID userId, UUID applicationId) {
        return access.permissionNames(userId, applicationId);
    }
}
