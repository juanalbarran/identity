package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface RolePermissionJpaRepository extends JpaRepository<RolePermissionEntity, RolePermissionId> {

    List<RolePermissionEntity> findAllByIdRoleId(UUID roleId);
}
