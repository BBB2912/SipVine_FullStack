package com.gsips.gsips_api.controller;

import com.gsips.gsips_api.entity.Account;
import com.gsips.gsips_api.entity.Role;
import com.gsips.gsips_api.exception.BusinessRuleException;
import com.gsips.gsips_api.repository.AccountRepository;
import com.gsips.gsips_api.repository.RoleRepository;
import com.gsips.gsips_api.security.JwtUtil;
import com.gsips.gsips_api.security.TokenBlacklistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;

@Tag(name = "Auth & Accounts", description = "Token refresh and logout")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired private JwtUtil jwtUtil;
    @Autowired private TokenBlacklistService blacklistService;
    @Autowired private AccountRepository accountRepo;
    @Autowired private RoleRepository roleRepo;

    @Value("${gsips.jwt.expiration}")
    private long accessExpirationMs;

    @Value("${gsips.jwt.refresh-expiration}")
    private long refreshExpirationMs;

    // POST /api/auth/refresh — PUBLIC
    @Operation(
        summary = "Refresh access token",
        description = "Uses the refreshToken HttpOnly cookie to issue a new access token. " +
                      "No body needed."
    )
    @PostMapping("/refresh")
    public ResponseEntity<Map<String, Object>> refresh(HttpServletRequest request) {
        String refreshToken = extractRefreshCookie(request);

        if (refreshToken == null)
            throw new BusinessRuleException("No refresh token found. Please login again.");

        if (!jwtUtil.isValid(refreshToken) || !jwtUtil.isRefreshToken(refreshToken))
            throw new BusinessRuleException(
                    "Refresh token is invalid or expired. Please login again.");

        if (blacklistService.isBlacklisted(refreshToken))
            throw new BusinessRuleException(
                    "Session has been invalidated. Please login again.");

        UUID accountId = jwtUtil.extractAccountId(refreshToken);
        Account account = accountRepo.findById(accountId)
                .filter(a -> a.getDeletedAt() == null && "active".equals(a.getStatus()))
                .orElseThrow(() -> new BusinessRuleException(
                        "Account not found or inactive."));

        // Fetch current role name — may have changed since last login
        String roleName = roleRepo.findById(account.getRoleId())
                .map(r -> r.getName().toUpperCase().replace(" ", "_"))
                .orElse("INVESTOR");

        String newAccessToken = jwtUtil.generateToken(
                account.getId(), account.getEmail(),
                account.getRoleId(), roleName);

        return ResponseEntity.ok(Map.of(
                "accessToken", newAccessToken,
                "tokenType",   "Bearer",
                "expiresIn",   accessExpirationMs / 1000,
                "roleName",    roleName
        ));
    }

    // POST /api/auth/logout — PROTECTED
    @Operation(
        summary = "Logout — blacklists token and clears refresh cookie",
        description = "Both the access token and refresh token are invalidated immediately."
    )
    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(
            HttpServletRequest request,
            HttpServletResponse response) {

        // Blacklist access token
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            blacklistService.blacklist(authHeader.substring(7));
        }

        // Blacklist refresh token
        String refreshToken = extractRefreshCookie(request);
        if (refreshToken != null) {
            blacklistService.blacklist(refreshToken);
        }

        // Clear cookie
        Cookie clear = new Cookie("refreshToken", "");
        clear.setHttpOnly(true);
        clear.setSecure(false);
        clear.setPath("/api/auth/refresh");
        clear.setMaxAge(0);
        response.addCookie(clear);

        return ResponseEntity.ok(Map.of("message", "Logged out successfully."));
    }

    private String extractRefreshCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        return Arrays.stream(cookies)
                .filter(c -> "refreshToken".equals(c.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);
    }
}
