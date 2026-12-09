package com.jarsolutions.identity.directory.application.service;

import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jarsolutions.identity.directory.application.port.in.AccessQuery;
import com.jarsolutions.identity.directory.application.port.out.LoadAccessPort;

@Service
@Transactional(readOnly = true)
class AccessQueryService implements AccessQuery {

    private final LoadAccessPort access;

    AccessQueryService(LoadAccessPort access) {
        this.access = access;
    }

    @Override
    public boolean hasAccess(UUID userId, UUID applicationId) {
        return access.hasAccess(userId, applicationId);
    }

    @Override
    public Set<String> permissionNames(UUID userId, UUID applicationId) {
        return access.permissionNames(userId, applicationId);
    }
}
