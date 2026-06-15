package com.gsips.gsips_api.unit.security;

import com.gsips.gsips_api.security.JwtUtil;
import org.junit.jupiter.api.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@DisplayName("JwtUtil — Token Generation and Validation")
class JwtUtilTest {

    private JwtUtil jwtUtil;
    private UUID    accountId;
    private UUID    roleId;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret",
                "gsips-test-secret-key-2026-mutual-funds-platform-secure-test");
        ReflectionTestUtils.setField(jwtUtil, "accessExpirationMs",  900_000L);
        ReflectionTestUtils.setField(jwtUtil, "refreshExpirationMs", 604_800_000L);
        accountId = UUID.randomUUID();
        roleId    = UUID.randomUUID();
    }

    // ── Access Token ──────────────────────────────────────────────────────────
    @Test @DisplayName("generateToken — produces non-null token")
    void generateToken_notNull() {
        assertThat(jwtUtil.generateToken(accountId, "t@gsips.com", roleId, "INVESTOR"))
                .isNotNull().isNotBlank();
    }

    @Test @DisplayName("generateToken — token has 3 parts")
    void generateToken_threeparts() {
        String token = jwtUtil.generateToken(accountId, "t@gsips.com", roleId, "INVESTOR");
        assertThat(token.split("\\.")).hasSize(3);
    }

    @Test @DisplayName("extractAccountId — returns correct UUID")
    void extractAccountId_correct() {
        String token = jwtUtil.generateToken(accountId, "t@gsips.com", roleId, "INVESTOR");
        assertThat(jwtUtil.extractAccountId(token)).isEqualTo(accountId);
    }

    @Test @DisplayName("extractEmail — returns correct email")
    void extractEmail_correct() {
        String token = jwtUtil.generateToken(accountId, "t@gsips.com", roleId, "INVESTOR");
        assertThat(jwtUtil.extractEmail(token)).isEqualTo("t@gsips.com");
    }

    @Test @DisplayName("extractRoleName — returns INVESTOR")
    void extractRoleName_correct() {
        String token = jwtUtil.generateToken(accountId, "t@gsips.com", roleId, "INVESTOR");
        assertThat(jwtUtil.extractRoleName(token)).isEqualTo("INVESTOR");
    }

    @Test @DisplayName("extractRoleName — returns SUPER_ADMIN")
    void extractRoleName_admin() {
        String token = jwtUtil.generateToken(accountId, "admin@gsips.com", roleId, "SUPER_ADMIN");
        assertThat(jwtUtil.extractRoleName(token)).isEqualTo("SUPER_ADMIN");
    }

    @Test @DisplayName("isValid — true for valid token")
    void isValid_valid() {
        String token = jwtUtil.generateToken(accountId, "t@gsips.com", roleId, "INVESTOR");
        assertThat(jwtUtil.isValid(token)).isTrue();
    }

    @Test @DisplayName("isValid — false for tampered token")
    void isValid_tampered() {
        String token = jwtUtil.generateToken(accountId, "t@gsips.com", roleId, "INVESTOR");

        // NOTE: simply appending a character (token + "X") is not a reliable way to
        // tamper a JWT — appending one char to a base64url segment can produce an
        // incomplete trailing group that some decoders silently ignore, decoding to
        // the SAME bytes as the original signature and passing verification.
        // Instead, flip a character in the middle of the PAYLOAD segment. This
        // guarantees the signed content differs from what was originally signed,
        // so signature verification reliably fails.
        String[] parts = token.split("\\.");
        char[] payloadChars = parts[1].toCharArray();
        int mid = payloadChars.length / 2;
        payloadChars[mid] = (payloadChars[mid] == 'a') ? 'b' : 'a';
        String tampered = parts[0] + "." + new String(payloadChars) + "." + parts[2];

        assertThat(jwtUtil.isValid(tampered)).isFalse();
    }

    @Test @DisplayName("isValid — false for garbage")
    void isValid_garbage() {
        assertThat(jwtUtil.isValid("not.a.token")).isFalse();
    }

    @Test @DisplayName("isAccessToken — true for access token")
    void isAccessToken_true() {
        String token = jwtUtil.generateToken(accountId, "t@gsips.com", roleId, "INVESTOR");
        assertThat(jwtUtil.isAccessToken(token)).isTrue();
    }

    @Test @DisplayName("isAccessToken — false for refresh token")
    void isAccessToken_falseForRefresh() {
        String refresh = jwtUtil.generateRefreshToken(accountId);
        assertThat(jwtUtil.isAccessToken(refresh)).isFalse();
    }

    // ── Refresh Token ─────────────────────────────────────────────────────────
    @Test @DisplayName("generateRefreshToken — produces token")
    void generateRefreshToken_notNull() {
        assertThat(jwtUtil.generateRefreshToken(accountId)).isNotNull();
    }

    @Test @DisplayName("isRefreshToken — true for refresh token")
    void isRefreshToken_true() {
        String refresh = jwtUtil.generateRefreshToken(accountId);
        assertThat(jwtUtil.isRefreshToken(refresh)).isTrue();
    }

    @Test @DisplayName("extractAccountId from refresh token")
    void extractAccountId_fromRefresh() {
        String refresh = jwtUtil.generateRefreshToken(accountId);
        assertThat(jwtUtil.extractAccountId(refresh)).isEqualTo(accountId);
    }

    @Test @DisplayName("two users get different tokens")
    void differentUsers_differentTokens() {
        String t1 = jwtUtil.generateToken(UUID.randomUUID(), "a@g.com", roleId, "INVESTOR");
        String t2 = jwtUtil.generateToken(UUID.randomUUID(), "b@g.com", roleId, "INVESTOR");
        assertThat(t1).isNotEqualTo(t2);
    }
}
