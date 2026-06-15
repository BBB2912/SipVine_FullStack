package com.gsips.gsips_api.unit.service;

import com.gsips.gsips_api.entity.Role;
import com.gsips.gsips_api.exception.ResourceNotFoundException;
import com.gsips.gsips_api.repository.RoleRepository;
import com.gsips.gsips_api.service.impl.RoleServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RoleService — Role Lookups")
class RoleServiceTest {

    @Mock RoleRepository roleRepo;
    @InjectMocks RoleServiceImpl roleService;

    private Role investorRole;
    private UUID  roleId;

    @BeforeEach
    void setUp() {
        roleId = UUID.randomUUID();
        investorRole = new Role();
        investorRole.setId(roleId);
        investorRole.setName("investor");
        investorRole.setDescription("Investor role");
    }

    // ── GET BY ID ─────────────────────────────────────────────────────────────
    @Test @DisplayName("getById — returns role when found")
    void getById_found() {
        when(roleRepo.findById(roleId)).thenReturn(Optional.of(investorRole));
        Role result = roleService.getById(roleId);
        assertThat(result.getName()).isEqualTo("investor");
    }

    @Test @DisplayName("getById — throws ResourceNotFoundException when missing")
    void getById_notFound() {
        when(roleRepo.findById(any())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> roleService.getById(UUID.randomUUID()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── GET BY NAME ───────────────────────────────────────────────────────────
    @Test @DisplayName("getByName — returns role when found")
    void getByName_found() {
        when(roleRepo.findByName("investor")).thenReturn(Optional.of(investorRole));
        Role result = roleService.getByName("investor");
        assertThat(result.getId()).isEqualTo(roleId);
    }

    @Test @DisplayName("getByName — throws ResourceNotFoundException when missing")
    void getByName_notFound() {
        when(roleRepo.findByName("ghost")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> roleService.getByName("ghost"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── GET ALL ───────────────────────────────────────────────────────────────
    @Test @DisplayName("getAll — returns roles ordered by name")
    void getAll_returnsList() {
        Role adminRole = new Role();
        adminRole.setId(UUID.randomUUID());
        adminRole.setName("admin");

        when(roleRepo.findAllByOrderByNameAsc())
                .thenReturn(List.of(adminRole, investorRole));

        List<Role> result = roleService.getAll();
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getName()).isEqualTo("admin");
    }

    @Test @DisplayName("getAll — returns empty list when no roles")
    void getAll_empty() {
        when(roleRepo.findAllByOrderByNameAsc()).thenReturn(List.of());
        assertThat(roleService.getAll()).isEmpty();
    }
}
