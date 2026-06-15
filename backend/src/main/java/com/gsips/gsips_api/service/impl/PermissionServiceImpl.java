package com.gsips.gsips_api.service.impl;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.Permission;
import com.gsips.gsips_api.entity.RolePermission;
import com.gsips.gsips_api.exception.*;
import com.gsips.gsips_api.repository.PermissionRepository;
import com.gsips.gsips_api.repository.RolePermissionRepository;
import com.gsips.gsips_api.service.interfaces.PermissionService;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class PermissionServiceImpl implements PermissionService {

    @Autowired private PermissionRepository permRepo;
    @Autowired private RolePermissionRepository rolePermRepo;

    @Override
    @Transactional
    public Permission create(CreatePermissionDTO dto) {
        permRepo.findByPageKey(dto.getPageKey())
                .ifPresent(p -> { throw new DuplicateResourceException("Permission '" + dto.getPageKey() + "' already exists."); });
        Permission p = new Permission();
        p.setPageKey(dto.getPageKey().trim());
        p.setLabel(dto.getLabel().trim());
        return permRepo.save(p);
    }

    @Override public Permission getById(UUID id)         { return permRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Permission", id)); }
    @Override public List<Permission> getAll()           { return permRepo.findAllByOrderByPageKeyAsc(); }

    @Override
    @Transactional
    public RolePermission upsertRolePermission(UUID roleId, UpsertRolePermissionDTO dto) {
        RolePermission.RolePermissionId pkId =
                new RolePermission.RolePermissionId(roleId, dto.getPermissionId());
        RolePermission rp = rolePermRepo.findById(pkId)
                .orElse(new RolePermission());
        rp.setRoleId(roleId);
        rp.setPermissionId(dto.getPermissionId());
        rp.setCanAccess(dto.isCanAccess());
        rp.setCanWrite(dto.isCanWrite());
        return rolePermRepo.save(rp);
    }

    @Override public List<RolePermission> getPermissionsForRole(UUID roleId)   { return rolePermRepo.findByRoleId(roleId); }
    @Override public boolean hasAccess(UUID roleId, String pageKey)            { return rolePermRepo.hasAccess(roleId, pageKey); }
    @Override public boolean canWrite(UUID roleId, String pageKey)             { return rolePermRepo.canWrite(roleId, pageKey); }

    @Override
    @Transactional
    public void deleteRolePermission(UUID roleId, UUID permissionId) {
        rolePermRepo.deleteByRoleIdAndPermissionId(roleId, permissionId);
    }
}
