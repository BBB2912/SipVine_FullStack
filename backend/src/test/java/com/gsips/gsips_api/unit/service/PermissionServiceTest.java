package com.gsips.gsips_api.unit.service;

import com.gsips.gsips_api.dto.CreatePermissionDTO;
import com.gsips.gsips_api.dto.UpsertRolePermissionDTO;
import com.gsips.gsips_api.entity.Permission;
import com.gsips.gsips_api.entity.RolePermission;
import com.gsips.gsips_api.exception.*;
import com.gsips.gsips_api.repository.PermissionRepository;
import com.gsips.gsips_api.repository.RolePermissionRepository;
import com.gsips.gsips_api.service.impl.PermissionServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@org.mockito.junit.jupiter.MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
@DisplayName("PermissionService — Role-Permission Management")
class PermissionServiceTest {

    @Mock PermissionRepository permRepo;
    @Mock RolePermissionRepository rolePermRepo;
    @InjectMocks PermissionServiceImpl permissionService;

    private UUID permissionId;
    private UUID roleId;
    private Permission permission;

    @BeforeEach
    void setUp() {
        permissionId = UUID.randomUUID();
        roleId = UUID.randomUUID();
        permission = new Permission();
        permission.setId(permissionId);
        permission.setPageKey("admin.users");
        permission.setLabel("User Management");
    }

    // ── CREATE ────────────────────────────────────────────────────────────────
    @Test @DisplayName("create — success when pageKey is unique")
    void create_success() {
        CreatePermissionDTO dto = new CreatePermissionDTO();
        dto.setPageKey("admin.tickets");
        dto.setLabel("Ticket Management");

        when(permRepo.findByPageKey("admin.tickets")).thenReturn(Optional.empty());
        when(permRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Permission result = permissionService.create(dto);
        assertThat(result.getPageKey()).isEqualTo("admin.tickets");
        assertThat(result.getLabel()).isEqualTo("Ticket Management");
    }

    @Test @DisplayName("create — throws DuplicateResourceException when pageKey exists")
    void create_duplicate() {
        CreatePermissionDTO dto = new CreatePermissionDTO();
        dto.setPageKey("admin.users");
        dto.setLabel("User Management");

        when(permRepo.findByPageKey("admin.users")).thenReturn(Optional.of(permission));

        assertThatThrownBy(() -> permissionService.create(dto))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("already exists");
    }

    // ── GET BY ID ─────────────────────────────────────────────────────────────
    @Test @DisplayName("getById — returns permission when found")
    void getById_found() {
        when(permRepo.findById(permissionId)).thenReturn(Optional.of(permission));
        assertThat(permissionService.getById(permissionId).getPageKey()).isEqualTo("admin.users");
    }

    @Test @DisplayName("getById — throws ResourceNotFoundException when missing")
    void getById_notFound() {
        when(permRepo.findById(any())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> permissionService.getById(UUID.randomUUID()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── GET ALL ───────────────────────────────────────────────────────────────
    @Test @DisplayName("getAll — returns permissions ordered by pageKey")
    void getAll_returnsList() {
        when(permRepo.findAllByOrderByPageKeyAsc()).thenReturn(List.of(permission));
        assertThat(permissionService.getAll()).hasSize(1);
    }

    // ── UPSERT ROLE PERMISSION ────────────────────────────────────────────────
    @Test @DisplayName("upsertRolePermission — creates new entry when none exists")
    void upsert_createsNew() {
        UpsertRolePermissionDTO dto = new UpsertRolePermissionDTO();
        dto.setPermissionId(permissionId);
        dto.setCanAccess(true);
        dto.setCanWrite(false);

        when(rolePermRepo.findById(any(RolePermission.RolePermissionId.class)))
                .thenReturn(Optional.empty());
        when(rolePermRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        RolePermission result = permissionService.upsertRolePermission(roleId, dto);

        assertThat(result.getRoleId()).isEqualTo(roleId);
        assertThat(result.getPermissionId()).isEqualTo(permissionId);
        assertThat(result.isCanAccess()).isTrue();
        assertThat(result.isCanWrite()).isFalse();
    }

    @Test @DisplayName("upsertRolePermission — updates existing entry")
    void upsert_updatesExisting() {
        RolePermission existing = new RolePermission();
        existing.setRoleId(roleId);
        existing.setPermissionId(permissionId);
        existing.setCanAccess(false);
        existing.setCanWrite(false);

        UpsertRolePermissionDTO dto = new UpsertRolePermissionDTO();
        dto.setPermissionId(permissionId);
        dto.setCanAccess(true);
        dto.setCanWrite(true);

        when(rolePermRepo.findById(any(RolePermission.RolePermissionId.class)))
                .thenReturn(Optional.of(existing));
        when(rolePermRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        RolePermission result = permissionService.upsertRolePermission(roleId, dto);

        assertThat(result.isCanAccess()).isTrue();
        assertThat(result.isCanWrite()).isTrue();
        verify(rolePermRepo).save(existing);
    }

    // ── GET PERMISSIONS FOR ROLE ──────────────────────────────────────────────
    @Test @DisplayName("getPermissionsForRole — returns list for role")
    void getPermissionsForRole_returnsList() {
        RolePermission rp = new RolePermission();
        rp.setRoleId(roleId);
        rp.setPermissionId(permissionId);

        when(rolePermRepo.findByRoleId(roleId)).thenReturn(List.of(rp));
        assertThat(permissionService.getPermissionsForRole(roleId)).hasSize(1);
    }

    // ── HAS ACCESS / CAN WRITE ────────────────────────────────────────────────
    @Test @DisplayName("hasAccess — returns true when role has access")
    void hasAccess_true() {
        when(rolePermRepo.hasAccess(roleId, "admin.users")).thenReturn(true);
        assertThat(permissionService.hasAccess(roleId, "admin.users")).isTrue();
    }

    @Test @DisplayName("hasAccess — returns false when role lacks access")
    void hasAccess_false() {
        when(rolePermRepo.hasAccess(roleId, "admin.users")).thenReturn(false);
        assertThat(permissionService.hasAccess(roleId, "admin.users")).isFalse();
    }

    @Test @DisplayName("canWrite — returns true when role can write")
    void canWrite_true() {
        when(rolePermRepo.canWrite(roleId, "admin.users")).thenReturn(true);
        assertThat(permissionService.canWrite(roleId, "admin.users")).isTrue();
    }

    @Test @DisplayName("canWrite — returns false when role cannot write")
    void canWrite_false() {
        when(rolePermRepo.canWrite(roleId, "admin.users")).thenReturn(false);
        assertThat(permissionService.canWrite(roleId, "admin.users")).isFalse();
    }

    // ── DELETE ROLE PERMISSION ────────────────────────────────────────────────
    @Test @DisplayName("deleteRolePermission — calls repository delete")
    void deleteRolePermission_callsRepo() {
        doNothing().when(rolePermRepo).deleteByRoleIdAndPermissionId(roleId, permissionId);
        permissionService.deleteRolePermission(roleId, permissionId);
        verify(rolePermRepo).deleteByRoleIdAndPermissionId(roleId, permissionId);
    }
}
