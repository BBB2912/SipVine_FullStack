package com.gsips.gsips_api.repository;

import com.gsips.gsips_api.entity.RolePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RolePermissionRepository extends JpaRepository<RolePermission, RolePermission.RolePermissionId> {

    // findByRoleId — replaces findByRoleId(UUID)
    List<RolePermission> findByRoleId(UUID roleId);

    // findByPermissionId — replaces findByPermissionId(UUID)
    List<RolePermission> findByPermissionId(UUID permissionId);

    // find — replaces find(UUID, UUID)
    Optional<RolePermission> findByRoleIdAndPermissionId(UUID roleId, UUID permissionId);

    // hasAccess — replaces hasAccess(UUID, String)
    @Query("SELECT CASE WHEN COUNT(rp) > 0 THEN true ELSE false END " +
           "FROM RolePermission rp JOIN Permission p ON p.id = rp.permissionId " +
           "WHERE rp.roleId = :roleId AND p.pageKey = :pageKey AND rp.canAccess = true")
    boolean hasAccess(@Param("roleId") UUID roleId, @Param("pageKey") String pageKey);

    // canWrite — replaces canWrite(UUID, String)
    @Query("SELECT CASE WHEN COUNT(rp) > 0 THEN true ELSE false END " +
           "FROM RolePermission rp JOIN Permission p ON p.id = rp.permissionId " +
           "WHERE rp.roleId = :roleId AND p.pageKey = :pageKey AND rp.canWrite = true")
    boolean canWrite(@Param("roleId") UUID roleId, @Param("pageKey") String pageKey);

    // deleteAllForRole — replaces sp_role_permission_delete_all_for_role
    @Modifying
    @Query("DELETE FROM RolePermission rp WHERE rp.roleId = :roleId")
    void deleteAllByRoleId(@Param("roleId") UUID roleId);

    // delete one entry — replaces sp_role_permission_delete
    @Modifying
    @Query("DELETE FROM RolePermission rp WHERE rp.roleId = :roleId AND rp.permissionId = :permissionId")
    void deleteByRoleIdAndPermissionId(@Param("roleId") UUID roleId,
                                       @Param("permissionId") UUID permissionId);
}
