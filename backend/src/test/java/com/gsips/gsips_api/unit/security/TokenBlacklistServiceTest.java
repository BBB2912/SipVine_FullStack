package com.gsips.gsips_api.unit.security;

import com.gsips.gsips_api.security.TokenBlacklistService;
import org.junit.jupiter.api.*;
import static org.assertj.core.api.Assertions.*;

@DisplayName("TokenBlacklistService — Logout Token Invalidation")
class TokenBlacklistServiceTest {

    private TokenBlacklistService service;

    @BeforeEach void setUp() { service = new TokenBlacklistService(); }

    @Test @DisplayName("new token is not blacklisted")
    void newToken_notBlacklisted() {
        assertThat(service.isBlacklisted("brand.new.token")).isFalse();
    }

    @Test @DisplayName("blacklisted token is detected")
    void blacklisted_detected() {
        service.blacklist("some.jwt.token");
        assertThat(service.isBlacklisted("some.jwt.token")).isTrue();
    }

    @Test @DisplayName("blacklisting does not affect other tokens")
    void blacklist_isolates() {
        service.blacklist("token.one");
        assertThat(service.isBlacklisted("token.two")).isFalse();
    }

    @Test @DisplayName("blacklisting is idempotent")
    void blacklist_idempotent() {
        service.blacklist("tok");
        service.blacklist("tok");
        assertThat(service.isBlacklisted("tok")).isTrue();
    }

    @Test @DisplayName("multiple tokens can be blacklisted")
    void blacklist_multiple() {
        service.blacklist("t1");
        service.blacklist("t2");
        service.blacklist("t3");
        assertThat(service.isBlacklisted("t1")).isTrue();
        assertThat(service.isBlacklisted("t2")).isTrue();
        assertThat(service.isBlacklisted("t3")).isTrue();
    }
}
