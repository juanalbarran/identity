package com.jarsolutions.identity.access.infrastructure.out.persistence;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PermissionJpaRepository extends JpaRepository<PermissionEntity, UUID> {

    List<PermissionEntity> findAllByApplicationId(UUID applicationId);

    Optional<PermissionEntity> findByApplicationIdAndName(UUID applicationId, String name);

    /** The names of the permissions a user holds in an application, through their roles. */
    @Query("""
            select distinct p.name
            from UserRoleEntity ur, RolePermissionEntity rp, PermissionEntity p
            where ur.id.userId = :userId
              and ur.applicationId = :applicationId
              and rp.id.roleId = ur.id.roleId
              and p.id = rp.id.permissionId
            """)
    Set<String> findPermissionNamesByUserIdAndApplicationId(
            @Param("userId") UUID userId, @Param("applicationId") UUID applicationId);
}
