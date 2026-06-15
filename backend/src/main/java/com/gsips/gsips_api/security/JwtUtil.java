package com.gsips.gsips_api.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.UUID;

/**
 * JWT token generation and validation.
 *
 * Access token payload:
 *   - sub       : accountId (UUID string)
 *   - email     : account email
 *   - roleId    : role UUID string
 *   - roleName  : role name e.g. INVESTOR, SUPER_ADMIN, MODERATOR
 *   - type      : "access"
 *
 * Refresh token payload:
 *   - sub       : accountId
 *   - type      : "refresh"
 *
 * roleName in UPPERCASE is used by Spring Security hasRole() checks.
 * Spring's hasRole("INVESTOR") matches authority "ROLE_INVESTOR"
 */
@Component
public class JwtUtil {

    @Value("${gsips.jwt.secret}")
    private String secret;

    @Value("${gsips.jwt.expiration}")
    private long accessExpirationMs;

    @Value("${gsips.jwt.refresh-expiration}")
    private long refreshExpirationMs;

    private SecretKey getKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }

    // ── ACCESS TOKEN ──────────────────────────────────────────────────────────
    public String generateToken(UUID accountId, String email,
                                 UUID roleId, String roleName) {
        return Jwts.builder()
                .subject(accountId.toString())
                .claim("email",    email)
                .claim("roleId",   roleId.toString())
                .claim("roleName", roleName.toUpperCase()) // INVESTOR, SUPER_ADMIN etc
                .claim("type",     "access")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + accessExpirationMs))
                .signWith(getKey())
                .compact();
    }

    // ── REFRESH TOKEN ─────────────────────────────────────────────────────────
    public String generateRefreshToken(UUID accountId) {
        return Jwts.builder()
                .subject(accountId.toString())
                .claim("type", "refresh")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + refreshExpirationMs))
                .signWith(getKey())
                .compact();
    }

    // ── EXTRACTION ────────────────────────────────────────────────────────────
    public UUID extractAccountId(String token) {
        return UUID.fromString(getClaims(token).getSubject());
    }

    public String extractEmail(String token) {
        return getClaims(token).get("email", String.class);
    }

    public UUID extractRoleId(String token) {
        return UUID.fromString(getClaims(token).get("roleId", String.class));
    }

    public String extractRoleName(String token) {
        return getClaims(token).get("roleName", String.class);
    }

    public String extractType(String token) {
        return getClaims(token).get("type", String.class);
    }

    // ── VALIDATION ────────────────────────────────────────────────────────────
    public boolean isValid(String token) {
        try {
            getClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public boolean isAccessToken(String token) {
        try { return "access".equals(extractType(token)); }
        catch (Exception e) { return false; }
    }

    public boolean isRefreshToken(String token) {
        try { return "refresh".equals(extractType(token)); }
        catch (Exception e) { return false; }
    }

    private Claims getClaims(String token) {
        return Jwts.parser()
                .verifyWith(getKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
