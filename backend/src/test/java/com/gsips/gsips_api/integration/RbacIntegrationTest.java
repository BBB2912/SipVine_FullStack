package com.gsips.gsips_api.integration;

import org.junit.jupiter.api.*;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * RBAC Integration Tests — Role Isolation
 *
 * Key understanding:
 * - SecurityConfig blocks → returns 403 Forbidden
 * - Controller throws BusinessRuleException → returns 400 Bad Request
 * - Both mean ACCESS DENIED but different HTTP codes
 *
 * 403 = Spring Security blocked it (no token, wrong role at gateway)
 * 400 = Controller rejected it (wrong role, ownership violation)
 */
@DisplayName("RBAC — Role Isolation Integration Tests")
class RbacIntegrationTest extends BaseIntegrationTest {

    private String investorToken;
    private String adminToken;
    private String moderatorToken;
    private String supportToken;
    private String analystToken;

    @BeforeEach
    void setUpTokens() {
        investorToken  = investorToken("inv@gsips.com");
        adminToken     = adminToken("adm@gsips.com");
        moderatorToken = moderatorToken("mod@gsips.com");
        supportToken   = supportToken("sup@gsips.com");
        analystToken   = analystToken("ana@gsips.com");
    }

    // ── NO TOKEN — SecurityConfig blocks → 403 ───────────────────────────────
    @Test @DisplayName("No token → 403 on all protected endpoints")
    void noToken_allReturn403() throws Exception {
        mockMvc.perform(get("/api/sips")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/tickets")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/portfolio/summary")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/notifications")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/accounts")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/audit-logs")).andExpect(status().isForbidden());
    }

    // ── INVALID TOKEN — SecurityConfig blocks → 403 ──────────────────────────
    @Test @DisplayName("Invalid token → 403")
    void invalidToken_403() throws Exception {
        mockMvc.perform(get("/api/sips")
                .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isForbidden());
    }

    // ── INVESTOR BLOCKED BY SecurityConfig → 403 ─────────────────────────────
    @Test @DisplayName("Investor → GET /api/accounts → 403 (SecurityConfig blocks)")
    void investor_cannotSeeAllAccounts() throws Exception {
        mockMvc.perform(get("/api/accounts")
                .header("Authorization", investorToken))
                .andExpect(status().isForbidden());
    }

    @Test @DisplayName("Investor → GET /api/audit-logs → 403 (SecurityConfig blocks)")
    void investor_cannotSeeAuditLogs() throws Exception {
        mockMvc.perform(get("/api/audit-logs")
                .header("Authorization", investorToken))
                .andExpect(status().isForbidden());
    }

    @Test @DisplayName("Investor → POST /api/funds → 403 (SecurityConfig blocks)")
    void investor_cannotCreateFunds() throws Exception {
        mockMvc.perform(post("/api/funds")
                .header("Authorization", investorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"amfiSchemeCode\":\"123\",\"amfiSchemeName\":\"Test\",\"fundType\":\"equity\"}"))
                .andExpect(status().isForbidden());
    }

    @Test @DisplayName("Investor → POST /api/admin/create-admin → 403 (SecurityConfig blocks)")
    void investor_cannotCreateAdmin() throws Exception {
        mockMvc.perform(post("/api/admin/create-admin")
                .header("Authorization", investorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"H\",\"email\":\"h@g.com\"," +
                         "\"password\":\"Test@1234\",\"roleName\":\"moderator\"}"))
                .andExpect(status().isForbidden());
    }

    // ── INVESTOR ALLOWED — own data ───────────────────────────────────────────
    @Test @DisplayName("Investor → GET /api/portfolio/summary → 200 own data")
    void investor_portfolioNoParam_returnsOwn() throws Exception {
        mockMvc.perform(get("/api/portfolio/summary")
                .header("Authorization", investorToken))
                .andExpect(status().isOk());
    }

    @Test @DisplayName("Investor → GET /api/tickets → 200 own tickets")
    void investor_getTickets_ownOnly() throws Exception {
        mockMvc.perform(get("/api/tickets")
                .header("Authorization", investorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test @DisplayName("Investor → GET /api/goals → 200 own goals")
    void investor_getGoals_ownOnly() throws Exception {
        mockMvc.perform(get("/api/goals")
                .header("Authorization", investorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test @DisplayName("Investor → GET /api/sips → 200 own SIPs")
    void investor_getSips_ownOnly() throws Exception {
        mockMvc.perform(get("/api/sips")
                .header("Authorization", investorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    // ── MODERATOR — controller blocks with 400 ────────────────────────────────
    @Test @DisplayName("Moderator → GET /api/sips → 400 (controller blocks)")
    void moderator_cannotSeeSips() throws Exception {
        mockMvc.perform(get("/api/sips")
                .header("Authorization", moderatorToken))
                .andExpect(status().isBadRequest());
    }

    @Test @DisplayName("Moderator → GET /api/tickets → 400 (controller blocks)")
    void moderator_cannotSeeTickets() throws Exception {
        mockMvc.perform(get("/api/tickets")
                .header("Authorization", moderatorToken))
                .andExpect(status().isBadRequest());
    }

    @Test @DisplayName("Moderator → GET /api/portfolio/summary → 400 (controller blocks)")
    void moderator_cannotSeePortfolio() throws Exception {
        mockMvc.perform(get("/api/portfolio/summary")
                .header("Authorization", moderatorToken))
                .andExpect(status().isBadRequest());
    }

    @Test @DisplayName("Moderator → GET /api/posts → 200 all posts")
    void moderator_canSeeAllPosts() throws Exception {
        mockMvc.perform(get("/api/posts")
                .header("Authorization", moderatorToken))
                .andExpect(status().isOk());
    }

    // ── SUPPORT AGENT — controller blocks with 400 ────────────────────────────
    @Test @DisplayName("Support → GET /api/sips → 400 (controller blocks)")
    void support_cannotSeeSips() throws Exception {
        mockMvc.perform(get("/api/sips")
                .header("Authorization", supportToken))
                .andExpect(status().isBadRequest());
    }

    @Test @DisplayName("Support → GET /api/portfolio/summary → 400 (controller blocks)")
    void support_cannotSeePortfolio() throws Exception {
        mockMvc.perform(get("/api/portfolio/summary")
                .header("Authorization", supportToken))
                .andExpect(status().isBadRequest());
    }

    @Test @DisplayName("Support → GET /api/tickets → 200 all tickets")
    void support_canSeeAllTickets() throws Exception {
        mockMvc.perform(get("/api/tickets")
                .header("Authorization", supportToken))
                .andExpect(status().isOk());
    }

    // ── ANALYST ───────────────────────────────────────────────────────────────
    @Test @DisplayName("Analyst → GET /api/audit-logs → 200")
    void analyst_canSeeAuditLogs() throws Exception {
        mockMvc.perform(get("/api/audit-logs")
                .header("Authorization", analystToken))
                .andExpect(status().isOk());
    }

    @Test @DisplayName("Analyst → GET /api/sips → 200 all SIPs")
    void analyst_canSeeAllSips() throws Exception {
        mockMvc.perform(get("/api/sips")
                .header("Authorization", analystToken))
                .andExpect(status().isOk());
    }

    @Test @DisplayName("Analyst → POST /api/funds → 403 (SecurityConfig blocks)")
    void analyst_cannotCreateFunds() throws Exception {
        mockMvc.perform(post("/api/funds")
                .header("Authorization", analystToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"amfiSchemeCode\":\"123\",\"amfiSchemeName\":\"T\"," +
                         "\"fundType\":\"equity\"}"))
                .andExpect(status().isForbidden());
    }

    // ── ADMIN ─────────────────────────────────────────────────────────────────
    @Test @DisplayName("Admin → GET /api/accounts → 200")
    void admin_canSeeAllAccounts() throws Exception {
        mockMvc.perform(get("/api/accounts")
                .header("Authorization", adminToken))
                .andExpect(status().isOk());
    }

    @Test @DisplayName("Admin → GET /api/portfolio/summary without param → 400 needs accountId")
    void admin_portfolioWithoutParam_400() throws Exception {
        mockMvc.perform(get("/api/portfolio/summary")
                .header("Authorization", adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("accountId")));
    }

    @Test @DisplayName("Admin → GET /api/sips → 200 all SIPs")
    void admin_canSeeAllSips() throws Exception {
        mockMvc.perform(get("/api/sips")
                .header("Authorization", adminToken))
                .andExpect(status().isOk());
    }

    @Test @DisplayName("Admin → GET /api/audit-logs → 200")
    void admin_canSeeAuditLogs() throws Exception {
        mockMvc.perform(get("/api/audit-logs")
                .header("Authorization", adminToken))
                .andExpect(status().isOk());
    }

    @Test @DisplayName("Admin → GET /api/tickets → 200 all tickets")
    void admin_canSeeAllTickets() throws Exception {
        mockMvc.perform(get("/api/tickets")
                .header("Authorization", adminToken))
                .andExpect(status().isOk());
    }

    @Test @DisplayName("Admin → GET /api/goals → 200 all goals")
    void admin_canSeeAllGoals() throws Exception {
        mockMvc.perform(get("/api/goals")
                .header("Authorization", adminToken))
                .andExpect(status().isOk());
    }

    // ── PUBLIC ENDPOINTS ──────────────────────────────────────────────────────
    @Test @DisplayName("Swagger UI — accessible without token")
    void swagger_accessible() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    @Test @DisplayName("Health check — accessible without token")
    void health_accessible() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }
}
