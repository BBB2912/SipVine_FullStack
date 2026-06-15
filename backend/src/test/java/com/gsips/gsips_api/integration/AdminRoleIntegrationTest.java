package com.gsips.gsips_api.integration;

import org.junit.jupiter.api.*;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("Admin Role Integration Tests — ADMIN vs SUPER_ADMIN access")
class AdminRoleIntegrationTest extends BaseIntegrationTest {

    private String adminToken;
    private String superAdminToken;
    private String investorToken;

    @BeforeEach
    void setUpTokens() {
        // normal admin
        adminToken      = token("admin_test@gsips.com", "ADMIN",
                            findOrCreateRole("admin"));
        superAdminToken = adminToken("superadmin_test@gsips.com");
        investorToken   = investorToken("investor_test@gsips.com");
    }

    // ── ADMIN can view accounts ───────────────────────────────────────────────

    @Test @DisplayName("GET /api/accounts — ADMIN gets 200")
    void adminCanViewAccounts() throws Exception {
        mockMvc.perform(get("/api/accounts")
                .header("Authorization", adminToken))
                .andExpect(status().isOk());
    }

    @Test @DisplayName("GET /api/accounts — INVESTOR gets 403")
    void investorCannotViewAccounts() throws Exception {
        mockMvc.perform(get("/api/accounts")
                .header("Authorization", investorToken))
                .andExpect(status().isForbidden());
    }

    // ── ADMIN cannot create admin accounts ───────────────────────────────────

    @Test @DisplayName("POST /api/admin/create-admin — ADMIN gets 403")
    void adminCannotCreateAdmin() throws Exception {
        mockMvc.perform(post("/api/admin/create-admin")
                .header("Authorization", adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"New Admin\",\"email\":\"new@gsips.com\"," +
                         "\"password\":\"Admin@1234\",\"roleName\":\"admin\"}"))
                .andExpect(status().isForbidden());
    }

    @Test @DisplayName("POST /api/admin/create-admin — SUPER_ADMIN gets 201")
    void superAdminCanCreateAdmin() throws Exception {
        mockMvc.perform(post("/api/admin/create-admin")
                .header("Authorization", superAdminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"New Admin\",\"email\":\"newadmin_" +
                         System.currentTimeMillis() + "@gsips.com\"," +
                         "\"password\":\"Admin@1234\",\"roleName\":\"admin\"}"))
                .andExpect(status().isCreated());
    }

    // ── ADMIN can view tickets ────────────────────────────────────────────────

    @Test @DisplayName("GET /api/tickets — ADMIN gets 200")
    void adminCanViewTickets() throws Exception {
        mockMvc.perform(get("/api/tickets")
                .header("Authorization", adminToken))
                .andExpect(status().isOk());
    }

    // ── ADMIN can view audit logs ─────────────────────────────────────────────

    @Test @DisplayName("GET /api/audit-logs — ADMIN gets 200")
    void adminCanViewAuditLogs() throws Exception {
        mockMvc.perform(get("/api/audit-logs")
                .header("Authorization", adminToken))
                .andExpect(status().isOk());
    }

    @Test @DisplayName("GET /api/audit-logs — INVESTOR gets 403")
    void investorCannotViewAuditLogs() throws Exception {
        mockMvc.perform(get("/api/audit-logs")
                .header("Authorization", investorToken))
                .andExpect(status().isForbidden());
    }

    // ── ADMIN can view posts ──────────────────────────────────────────────────

    @Test @DisplayName("GET /api/posts — ADMIN gets 200")
    void adminCanViewPosts() throws Exception {
        mockMvc.perform(get("/api/posts")
                .header("Authorization", adminToken))
                .andExpect(status().isOk());
    }

    // ── No token returns 403 (Spring Security default Http403ForbiddenEntryPoint) ──
    // No custom AuthenticationEntryPoint is configured in SecurityConfig, so the
    // default entry point returns 403 for missing/invalid credentials — NOT 401.
    // This matches RbacIntegrationTest.noToken_allReturn403() and
    // AuthIntegrationTest.noToken_403() for the same endpoints.

    @Test @DisplayName("GET /api/accounts — no token gets 403")
    void noTokenReturns403() throws Exception {
        mockMvc.perform(get("/api/accounts"))
                .andExpect(status().isForbidden());
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private String token(String email, String roleName,
                         com.gsips.gsips_api.entity.Role role) {
        com.gsips.gsips_api.entity.Account existing =
            accountRepo.findByEmailAndDeletedAtIsNull(email.toLowerCase()).orElse(null);
        if (existing != null) {
            return "Bearer " + jwtUtil.generateToken(
                    existing.getId(), existing.getEmail(),
                    existing.getRoleId(), roleName);
        }
        com.gsips.gsips_api.entity.Account a =
                new com.gsips.gsips_api.entity.Account();
        a.setRoleId(role.getId());
        a.setName("Test " + roleName);
        a.setEmail(email);
        a.setPasswordHash(
            com.gsips.gsips_api.service.impl.AccountServiceImpl
                .hashPassword("Test@1234"));
        a.setStatus("active");
        a.setPrefTheme("system");
        a.setPrefDateFormat("DD/MM/YYYY");
        a.setFailedLoginAttempts(0);
        com.gsips.gsips_api.entity.Account saved = accountRepo.save(a);
        return "Bearer " + jwtUtil.generateToken(
                saved.getId(), saved.getEmail(),
                saved.getRoleId(), roleName);
    }

    private com.gsips.gsips_api.entity.Role findOrCreateRole(String name) {
        return roleRepo.findByName(name).orElseGet(() -> {
            com.gsips.gsips_api.entity.Role r =
                new com.gsips.gsips_api.entity.Role();
            r.setName(name);
            r.setDescription(name + " role");
            return roleRepo.save(r);
        });
    }
}
