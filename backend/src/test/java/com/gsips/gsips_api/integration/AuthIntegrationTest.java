package com.gsips.gsips_api.integration;

import org.junit.jupiter.api.*;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("Auth API Integration Tests")
class AuthIntegrationTest extends BaseIntegrationTest {

    // ── REGISTER ──────────────────────────────────────────────────────────────
    @Test @DisplayName("POST /api/auth/register — 201 with accessToken")
    void register_success() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerBody("newuser@gsips.com", "Test@1234")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.account.email").value("newuser@gsips.com"))
                .andExpect(jsonPath("$.account.passwordHash").doesNotExist());
    }

    @Test @DisplayName("POST /api/auth/register — 409 for duplicate email")
    void register_duplicate() throws Exception {
        String dupEmail = "duptest_" + System.nanoTime() + "@gsips.com";
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerBody(dupEmail, "Test@1234")))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerBody(dupEmail, "Test@1234")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("already exists")));
    }

    @Test @DisplayName("POST /api/auth/register — 400 for weak password")
    void register_weakPassword() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerBody("weak@gsips.com", "password")))
                .andExpect(status().isBadRequest());
    }

    @Test @DisplayName("POST /api/auth/register — 400 for invalid email")
    void register_invalidEmail() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"T\",\"email\":\"notanemail\",\"password\":\"Test@1234\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test @DisplayName("POST /api/auth/register — passwordHash not in response")
    void register_noPasswordInResponse() throws Exception {
        MvcResult r = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerBody("safe@gsips.com", "Test@1234")))
                .andExpect(status().isCreated()).andReturn();
        String body = r.getResponse().getContentAsString();
        assert !body.contains("passwordHash") : "passwordHash must never be exposed";
    }

    @Test @DisplayName("POST /api/auth/register — token has roleName INVESTOR")
    void register_tokenHasRoleName() throws Exception {
        MvcResult r = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerBody("role@gsips.com", "Test@1234")))
                .andExpect(status().isCreated()).andReturn();
        String token = bodyField(r, "accessToken");
        assert jwtUtil.extractRoleName(token).equals("INVESTOR");
    }

    // ── LOGIN ─────────────────────────────────────────────────────────────────
    @Test @DisplayName("POST /api/auth/login — 200 with token")
    void login_success() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerBody("loginuser@gsips.com", "Test@1234")))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginBody("loginuser@gsips.com", "Test@1234")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }

    @Test @DisplayName("POST /api/auth/login — 404 for unknown email")
    void login_unknownEmail() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginBody("nobody@gsips.com", "Test@1234")))
                .andExpect(status().isNotFound());
    }

    @Test @DisplayName("POST /api/auth/login — 400 for wrong password")
    void login_wrongPassword() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerBody("wrongpw@gsips.com", "Test@1234")))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginBody("wrongpw@gsips.com", "Wrong@9999")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid credentials."));
    }

    @Test @DisplayName("POST /api/auth/login — account locked after 5 wrong attempts")
    void login_lockout() throws Exception {
        // NOTE: RateLimitFilter allows max 5 requests/minute per IP on
        // /api/auth/register, /api/auth/login and /api/auth/refresh combined.
        // This test alone needs 1 register + 5 failed logins + 1 final login = 7
        // requests, which would exceed that limit and return 429 instead of the
        // expected 400 (this is what was happening before this fix).
        // The account-lockout logic being tested here is a SEPARATE, DB-backed
        // mechanism (failedLoginAttempts on the account row) — unrelated to the
        // IP-based rate limiter. To test it in isolation, give each request a
        // distinct X-Forwarded-For header (RateLimitFilter.getClientIp() reads
        // this header first), so each request is counted against a different
        // "IP" and never trips the 5-requests-per-minute limit.
        mockMvc.perform(post("/api/auth/register")
                .header("X-Forwarded-For", "10.10.10.1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerBody("lockme@gsips.com", "Test@1234")))
                .andExpect(status().isCreated());
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/login")
                    .header("X-Forwarded-For", "10.10.10." + (i + 2))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(loginBody("lockme@gsips.com", "Wrong@9999")))
                    .andExpect(status().isBadRequest());
        }
        mockMvc.perform(post("/api/auth/login")
                .header("X-Forwarded-For", "10.10.10.99")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginBody("lockme@gsips.com", "Test@1234")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("locked")));
    }

    // ── FORGOT / RESET PASSWORD ───────────────────────────────────────────────
    @Test @DisplayName("POST /api/auth/forgot-password — 200 with resetToken")
    void forgotPassword_success() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerBody("forgot@gsips.com", "Test@1234")))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"forgot@gsips.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resetToken").isNotEmpty())
                .andExpect(jsonPath("$.expiresIn").value("15 minutes"));
    }

    @Test @DisplayName("POST /api/auth/forgot-password — 200 even for unknown email (no enumeration)")
    void forgotPassword_unknownEmail_noEnumeration() throws Exception {
        mockMvc.perform(post("/api/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"nobody@gsips.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test @DisplayName("POST /api/auth/reset-password — success flow")
    void resetPassword_fullFlow() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerBody("reset@gsips.com", "Test@1234")))
                .andExpect(status().isCreated());
        MvcResult forgot = mockMvc.perform(post("/api/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"reset@gsips.com\"}"))
                .andReturn();
        String token = bodyField(forgot, "resetToken");
        mockMvc.perform(post("/api/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + token + "\",\"newPassword\":\"New@2026!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(containsString("successfully")));
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginBody("reset@gsips.com", "New@2026!")))
                .andExpect(status().isOk());
    }

    @Test @DisplayName("POST /api/auth/reset-password — 400 for invalid token")
    void resetPassword_invalidToken() throws Exception {
        mockMvc.perform(post("/api/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"badtoken\",\"newPassword\":\"New@2026!\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test @DisplayName("POST /api/auth/reset-password — token cannot be reused")
    void resetPassword_tokenReuse() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerBody("reuse@gsips.com", "Test@1234")))
                .andExpect(status().isCreated());
        MvcResult forgot = mockMvc.perform(post("/api/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"reuse@gsips.com\"}"))
                .andReturn();
        String token = bodyField(forgot, "resetToken");
        mockMvc.perform(post("/api/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + token + "\",\"newPassword\":\"New@2026!\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + token + "\",\"newPassword\":\"Another@2026!\"}"))
                .andExpect(status().isBadRequest());
    }

    // ── SECURITY ──────────────────────────────────────────────────────────────
    @Test @DisplayName("Any protected API — 403 without token")
    void noToken_403() throws Exception {
        mockMvc.perform(get("/api/sips")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/notifications")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/portfolio/summary")).andExpect(status().isForbidden());
    }

    @Test @DisplayName("Any protected API — 403 with invalid token")
    void invalidToken_403() throws Exception {
        mockMvc.perform(get("/api/sips")
                .header("Authorization", "Bearer this.is.fake"))
                .andExpect(status().isForbidden());
    }
}
