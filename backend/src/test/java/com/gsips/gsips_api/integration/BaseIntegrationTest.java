package com.gsips.gsips_api.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gsips.gsips_api.entity.Account;
import com.gsips.gsips_api.entity.Role;
import com.gsips.gsips_api.repository.AccountRepository;
import com.gsips.gsips_api.repository.RoleRepository;
import com.gsips.gsips_api.security.JwtUtil;
import com.gsips.gsips_api.service.impl.AccountServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/**
 * Base class for all integration tests.
 * Uses H2 in-memory DB — no PostgreSQL needed.
 * Seeds investor and admin roles before each test.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
public abstract class BaseIntegrationTest {

    @Autowired protected MockMvc        mockMvc;
    @Autowired protected ObjectMapper   objectMapper;
    @Autowired protected JwtUtil        jwtUtil;
    @Autowired protected AccountRepository accountRepo;
    @Autowired protected RoleRepository    roleRepo;

    protected Role investorRole;
    protected Role adminRole;
    protected Role moderatorRole;
    protected Role supportRole;
    protected Role analystRole;

    protected Role normalAdminRole;

    @BeforeEach
    void seedRoles() {
        investorRole   = findOrCreate("investor");
        adminRole      = findOrCreate("super_admin");
        normalAdminRole = findOrCreate("admin");
        moderatorRole  = findOrCreate("moderator");
        supportRole    = findOrCreate("support_agent");
        analystRole    = findOrCreate("analyst");
    }

    // ── Token helpers ─────────────────────────────────────────────────────────

    protected String investorToken(String email) {
        return token(email, "INVESTOR", investorRole);
    }

    protected String adminToken(String email) {
        return token(email, "SUPER_ADMIN", adminRole);
    }

    protected String moderatorToken(String email) {
        return token(email, "MODERATOR", moderatorRole);
    }

    protected String supportToken(String email) {
        return token(email, "SUPPORT_AGENT", supportRole);
    }

    protected String analystToken(String email) {
        return token(email, "ANALYST", analystRole);
    }

    protected String normalAdminToken(String email) {
        return token(email, "ADMIN", normalAdminRole);
    }

    private String token(String email, String roleName, Role role) {
        // Find existing or create new — prevents duplicate email on re-run
        Account existing = accountRepo.findByEmailAndDeletedAtIsNull(email.toLowerCase())
                .orElse(null);
        if (existing != null) {
            return "Bearer " + jwtUtil.generateToken(
                    existing.getId(), existing.getEmail(),
                    existing.getRoleId(), roleName);
        }
        Account a = new Account();
        a.setRoleId(role.getId());
        a.setName("Test " + roleName);
        a.setEmail(email.toLowerCase());
        a.setPasswordHash(AccountServiceImpl.hashPassword("Test@1234"));
        a.setStatus("active");
        a.setPrefTheme("system");
        a.setPrefDateFormat("DD/MM/YYYY");
        a.setFailedLoginAttempts(0);
        // No phone — nullable, avoids unique constraint
        Account saved = accountRepo.save(a);
        return "Bearer " + jwtUtil.generateToken(
                saved.getId(), saved.getEmail(),
                saved.getRoleId(), roleName);
    }

    // ── JSON helpers ──────────────────────────────────────────────────────────

    protected String json(Object obj) throws Exception {
        return objectMapper.writeValueAsString(obj);
    }

    protected String bodyField(MvcResult result, String field) throws Exception {
        return objectMapper.readTree(
                result.getResponse().getContentAsString()).get(field).asText();
    }

    protected String registerAndGetToken(String email) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerBody(email, "Test@1234")))
                .andReturn();
        return "Bearer " + bodyField(r, "accessToken");
    }

    protected String registerBody(String email, String password) {
        // No phone — nullable field, avoid unique constraint violations
        return String.format(
            "{\"name\":\"Test User\",\"email\":\"%s\"," +
            "\"password\":\"%s\"}",
            email, password);
    }

    protected String loginBody(String email, String password) {
        return String.format(
            "{\"emailOrPhone\":\"%s\",\"password\":\"%s\"}",
            email, password);
    }

    private Role findOrCreate(String name) {
        return roleRepo.findByName(name).orElseGet(() -> {
            Role r = new Role();
            r.setName(name);
            r.setDescription(name + " role");
            return roleRepo.save(r);
        });
    }
}
