package com.gsips.gsips_api.controller;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.Account;
import com.gsips.gsips_api.entity.Role;
import com.gsips.gsips_api.exception.BusinessRuleException;
import com.gsips.gsips_api.exception.ResourceNotFoundException;
import com.gsips.gsips_api.repository.RoleRepository;
import com.gsips.gsips_api.security.AuthResponse;
import com.gsips.gsips_api.security.JwtUtil;
import com.gsips.gsips_api.service.interfaces.AccountService;
import com.gsips.gsips_api.service.interfaces.AuditLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Tag(name = "Auth & Accounts",
     description = "Register (investor), login, password reset, admin creation and account management")
@RestController
@RequestMapping("/api")
public class AccountController extends BaseController {

    @Autowired private AccountService accountService;
    @Autowired private AuditLogService auditLogService;
    @Autowired private RoleRepository roleRepo;
    @Autowired private JwtUtil jwtUtil;

    @Value("${gsips.jwt.expiration}")
    private long accessExpirationMs;

    @Value("${gsips.jwt.refresh-expiration}")
    private long refreshExpirationMs;

    // ── REGISTER — PUBLIC (always investor) ──────────────────────────────────
    @Operation(
        summary = "Register new investor account",
        description = "Public endpoint. All registrations get investor role automatically."
    )
    @PostMapping("/auth/register")
    public ResponseEntity<AuthResponse> register(
            @RequestBody @Valid RegisterRequestDTO dto,
            HttpServletResponse response) {

        Account account = accountService.register(dto);
        String roleName = getRoleNameFor(account.getRoleId());

        String accessToken  = jwtUtil.generateToken(
                account.getId(), account.getEmail(), account.getRoleId(), roleName);
        String refreshToken = jwtUtil.generateRefreshToken(account.getId());

        setRefreshCookie(response, refreshToken);
        logAudit(null, "system", "ACCOUNT_REGISTERED", "account",
                account.getId(), null,
                "{\"email\":\"" + account.getEmail() + "\",\"role\":\"" + roleName + "\"}");

        return ResponseEntity.status(201).body(
                new AuthResponse(accessToken, accessExpirationMs / 1000, account));
    }

    // ── LOGIN — PUBLIC ────────────────────────────────────────────────────────
    @Operation(
        summary = "Login — works for investor, moderator, support_agent, analyst, super_admin",
        description = "Returns accessToken with role claim. Role controls which APIs are accessible."
    )
    @PostMapping("/auth/login")
    public ResponseEntity<AuthResponse> login(
            @RequestBody @Valid LoginRequestDTO dto,
            HttpServletResponse response) {

        Account account = accountService.login(dto);
        String roleName = getRoleNameFor(account.getRoleId());

        String accessToken  = jwtUtil.generateToken(
                account.getId(), account.getEmail(), account.getRoleId(), roleName);
        String refreshToken = jwtUtil.generateRefreshToken(account.getId());

        setRefreshCookie(response, refreshToken);
        logAudit(account.getId(), "user", "ACCOUNT_LOGIN", "account",
                account.getId(), null,
                "{\"email\":\"" + account.getEmail() + "\",\"role\":\"" + roleName + "\"}");

        return ResponseEntity.ok(
                new AuthResponse(accessToken, accessExpirationMs / 1000, account));
    }

    // ── FORGOT PASSWORD — PUBLIC ──────────────────────────────────────────────
    @Operation(
        summary = "Forgot password — generates reset token",
        description = "Returns resetToken in response. Valid 15 minutes. Single-use."
    )
    @PostMapping("/auth/forgot-password")
    public ResponseEntity<Map<String, String>> forgotPassword(
            @RequestBody @Valid ForgotPasswordDTO dto) {
        return ResponseEntity.ok(accountService.forgotPassword(dto));
    }

    // ── RESET PASSWORD — PUBLIC ───────────────────────────────────────────────
    @Operation(
        summary = "Reset password using token from forgot-password",
        description = "Token expires in 15 min and can only be used once."
    )
    @PostMapping("/auth/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(
            @RequestBody @Valid ResetPasswordDTO dto) {
        accountService.resetPassword(dto);
        return ResponseEntity.ok(Map.of(
                "message", "Password reset successfully. Please login with your new password."));
    }

    // ── CREATE ADMIN — SUPER_ADMIN ONLY ──────────────────────────────────────
    @Operation(
        summary = "Create admin/staff account — SUPER_ADMIN only",
        description = "Creates accounts with roles: moderator, support_agent, analyst, super_admin. " +
                      "Use /api/auth/register for investor accounts."
    )
    @PostMapping("/admin/create-admin")
    public ResponseEntity<Account> createAdmin(
            @RequestBody @Valid CreateAdminDTO dto) {
        Account account = accountService.createAdmin(dto);
        logAudit(null, "admin", "ADMIN_ACCOUNT_CREATED", "account",
                account.getId(), null,
                "{\"email\":\"" + account.getEmail() +
                "\",\"role\":\"" + dto.getRoleName() + "\"}");
        return ResponseEntity.status(201).body(account);
    }

    // ── READ — SUPER_ADMIN ONLY ───────────────────────────────────────────────
    @Operation(summary = "Get all accounts — SUPER_ADMIN only")
    @GetMapping("/accounts")
    public ResponseEntity<List<Account>> getAll() {
        return ResponseEntity.ok(accountService.getAll());
    }

    @Operation(summary = "Get accounts by role — SUPER_ADMIN only")
    @GetMapping("/accounts/role/{roleId}")
    public ResponseEntity<List<Account>> getByRole(@PathVariable UUID roleId) {
        return ResponseEntity.ok(accountService.getByRoleId(roleId));
    }

    // ── GET CURRENT LOGGED IN USER ────────────────────────────────────────────
    @Operation(
        summary = "Get my account — any authenticated user",
        description = "Returns the account of the currently logged-in user. " +
                      "Frontend calls this on load to show profile name, email, role."
    )
    @GetMapping("/accounts/me")
    public ResponseEntity<Account> getMe(Authentication auth) {
        UUID accountId = getAccountId(auth);
        return ResponseEntity.ok(accountService.getById(accountId));
    }

    @Operation(summary = "Get account by ID — SUPER_ADMIN only")
    @GetMapping("/accounts/{id}")
    public ResponseEntity<Account> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(accountService.getById(id));
    }

    // ── UPDATE PROFILE — own account ─────────────────────────────────────────
    @Operation(summary = "Update my profile — name, phone, location, bio")
    @PutMapping("/accounts/{id}/profile")
    public ResponseEntity<Account> updateProfile(
            @PathVariable UUID id,
            @RequestBody @Valid UpdateProfileDTO dto,
            Authentication auth) {
        // Investors can only update their own profile
        ensureOwnerOrAdmin(id, auth);
        Account after = accountService.updateProfile(id, dto);
        logAudit(id, "user", "ACCOUNT_PROFILE_UPDATED", "account", id, null, null);
        return ResponseEntity.ok(after);
    }

    @Operation(summary = "Update display preferences")
    @PutMapping("/accounts/{id}/preferences")
    public ResponseEntity<Account> updatePreferences(
            @PathVariable UUID id,
            @RequestBody @Valid UpdatePreferencesDTO dto,
            Authentication auth) {
        ensureOwnerOrAdmin(id, auth);
        return ResponseEntity.ok(accountService.updatePreferences(id, dto));
    }

    // ── UPDATE STATUS — SUPER_ADMIN ONLY ─────────────────────────────────────
    @Operation(summary = "Suspend or reactivate account — SUPER_ADMIN only")
    @PutMapping("/accounts/{id}/status")
    public ResponseEntity<Account> updateStatus(
            @PathVariable UUID id,
            @RequestBody @Valid UpdateAccountStatusDTO dto,
            Authentication auth) {
        if ("ADMIN".equals(getRoleName(auth))) {
            Account target = accountService.getById(id);
            UUID investorRoleId = roleRepo.findByName("investor")
                .map(r -> r.getId()).orElse(null);
            if (!target.getRoleId().equals(investorRoleId))
                throw new BusinessRuleException(
                    "Admin accounts can only suspend or activate investor accounts.");
        }
        Account before = accountService.getById(id);
        Account after  = accountService.updateStatus(id, dto);
        logAudit(id, "admin", "ACCOUNT_STATUS_CHANGED", "account", id,
                "{\"status\":\"" + before.getStatus() + "\"}",
                "{\"status\":\"" + after.getStatus()  + "\"}");
        return ResponseEntity.ok(after);
    }

    // ── DELETE — SUPER_ADMIN ONLY ─────────────────────────────────────────────
    @Operation(summary = "Soft delete account — SUPER_ADMIN only")
    @DeleteMapping("/accounts/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id, Authentication auth) {
        if ("ADMIN".equals(getRoleName(auth))) {
            Account target = accountService.getById(id);
            UUID investorRoleId = roleRepo.findByName("investor")
                .map(r -> r.getId()).orElse(null);
            if (!target.getRoleId().equals(investorRoleId))
                throw new BusinessRuleException(
                    "Admin accounts can only delete investor accounts.");
        }
        logAudit(id, "admin", "ACCOUNT_DELETED", "account", id, null, null);
        accountService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ── HELPERS ───────────────────────────────────────────────────────────────

    /** Fetches role name from DB — used when generating JWT */
    private String getRoleNameFor(UUID roleId) {
        return roleRepo.findById(roleId)
                .map(r -> r.getName().toUpperCase().replace(" ", "_"))
                .orElse("INVESTOR");
    }

    /** Ensures the logged-in user is the account owner OR a super_admin */
    private void ensureOwnerOrAdmin(UUID targetId, Authentication auth) {
        UUID callerId = getAccountId(auth);
        String role   = getRoleName(auth);
        if (!callerId.equals(targetId) && !"SUPER_ADMIN".equals(role) && !"ADMIN".equals(role)) {
            throw new com.gsips.gsips_api.exception.BusinessRuleException(
                    "Access denied. You can only update your own account.");
        }
    }

    private void setRefreshCookie(HttpServletResponse response, String refreshToken) {
        Cookie cookie = new Cookie("refreshToken", refreshToken);
        cookie.setHttpOnly(true);
        cookie.setSecure(false); // set true in production
        cookie.setPath("/api/auth/refresh");
        cookie.setMaxAge((int)(refreshExpirationMs / 1000));
        response.addCookie(cookie);
    }

    private void logAudit(UUID actorId, String actorType, String action,
                           String entityType, UUID entityId,
                           String oldValues, String newValues) {
        try {
            CreateAuditLogDTO log = new CreateAuditLogDTO();
            log.setActorId(actorId);
            log.setActorType(actorType);
            log.setAction(action);
            log.setEntityType(entityType);
            log.setEntityId(entityId);
            log.setOldValues(oldValues);
            log.setNewValues(newValues);
            auditLogService.log(log);
        } catch (Exception ignored) {}
    }
}
