package com.gsips.gsips_api.service.impl;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.Account;
import com.gsips.gsips_api.entity.Role;
import com.gsips.gsips_api.exception.*;
import com.gsips.gsips_api.repository.AccountRepository;
import com.gsips.gsips_api.repository.RoleRepository;
import com.gsips.gsips_api.service.interfaces.AccountService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Pattern;
import com.gsips.gsips_api.dto.CreateAuditLogDTO;
import com.gsips.gsips_api.service.interfaces.AuditLogService;
import org.springframework.security.core.context.SecurityContextHolder;
import com.gsips.gsips_api.service.impl.NotificationHelper;

@Service
public class AccountServiceImpl implements AccountService {
    @Autowired private NotificationHelper notifHelper;
    @Autowired private AuditLogService auditLogService;

    @Autowired private AccountRepository accountRepo;
    @Autowired private RoleRepository roleRepo;
    @Autowired private AccountLockoutService lockoutService;

    private static final Pattern EMAIL = Pattern.compile(
            "^[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^[6-9]\\d{9}$");
    private static final Pattern PASSWORD_STRENGTH = Pattern.compile(
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&_#^])[A-Za-z\\d@$!%*?&_#^]{8,}$");

    private static final String INVESTOR_ROLE = "investor";
    private static final int    RESET_EXPIRY  = 15;

    // ── REGISTER — public, always investor ───────────────────────────────────
    @Override
    @Transactional
    public Account register(RegisterRequestDTO dto) {
        validateEmail(dto.getEmail());
        validatePhone(dto.getPhone());
        validatePasswordStrength(dto.getPassword());

        if (accountRepo.existsByEmailAndDeletedAtIsNull(
                dto.getEmail().trim().toLowerCase()))
            throw new DuplicateResourceException(
                    "An account with email '" + dto.getEmail() + "' already exists.");

        Role role = roleRepo.findByName(INVESTOR_ROLE)
                .orElseThrow(() -> new ResourceNotFoundException("Role", INVESTOR_ROLE));

        return accountRepo.save(buildAccount(dto.getName(), dto.getEmail(),
                dto.getPassword(), dto.getPhone(), dto.getLocation(),
                dto.getBio(), role.getId()));
    }

    // ── CREATE ADMIN — SUPER_ADMIN only ──────────────────────────────────────
    @Override
    @Transactional
    public Account createAdmin(CreateAdminDTO dto) {
        validateEmail(dto.getEmail());
        validatePhone(dto.getPhone());
        validatePasswordStrength(dto.getPassword());

        if (accountRepo.existsByEmailAndDeletedAtIsNull(
                dto.getEmail().trim().toLowerCase()))
            throw new DuplicateResourceException(
                    "An account with email '" + dto.getEmail() + "' already exists.");

        // Validate the role exists and is not investor
        Role role = roleRepo.findByName(dto.getRoleName().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Role", dto.getRoleName()));

        if (INVESTOR_ROLE.equals(role.getName()))
            throw new BusinessRuleException(
                    "Use /api/auth/register to create investor accounts.");

        Account saved = accountRepo.save(buildAccount(dto.getName(), dto.getEmail(),
                dto.getPassword(), dto.getPhone(), null, null, role.getId()));
        audit("ADMIN_CREATED","account",saved.getId(),null,
              "{\"name\":\""+dto.getName()+"\",\"role\":\""+dto.getRoleName()+"\"}");
        audit("ADMIN_CREATED", "account", saved.getId(), null,
              "{\"name\":\"" + dto.getName() + "\",\"role\":\"" + dto.getRoleName() + "\"}");
        return saved;
    }

    // ── LOGIN ─────────────────────────────────────────────────────────────────
    @Override
    public Account login(LoginRequestDTO dto) {
        Account a = accountRepo
                .findByEmailAndDeletedAtIsNullOrPhoneAndDeletedAtIsNull(
                        dto.getEmailOrPhone(), dto.getEmailOrPhone())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account", dto.getEmailOrPhone()));

        if (!"active".equals(a.getStatus()))
            throw new BusinessRuleException(
                    "Account is " + a.getStatus() + ". Please contact support.");

        if (a.getLockedUntil() != null
                && LocalDateTime.now().isBefore(a.getLockedUntil())) {
            long mins = java.time.Duration.between(
                    LocalDateTime.now(), a.getLockedUntil()).toMinutes() + 1;
            throw new BusinessRuleException(
                    "Account is temporarily locked. Try again in " + mins + " minute(s).");
        }

        if (!verifyPassword(dto.getPassword(), a.getPasswordHash())) {
            lockoutService.handleFailedAttempt(a);
            throw new BusinessRuleException("Invalid credentials.");
        }

        lockoutService.handleSuccessfulLogin(a);
        return a;
    }

    // ── FORGOT PASSWORD ───────────────────────────────────────────────────────
    @Override
    @Transactional
    public Map<String, String> forgotPassword(ForgotPasswordDTO dto) {
        Account a = accountRepo
                .findByEmailAndDeletedAtIsNull(dto.getEmail().trim().toLowerCase())
                .orElse(null);

        Map<String, String> response = new HashMap<>();

        if (a == null || !"active".equals(a.getStatus())) {
            response.put("message",
                    "If this email is registered, a reset token has been generated.");
            return response;
        }

        String token = UUID.randomUUID().toString().replace("-", "");
        a.setResetToken(token);
        a.setResetTokenExpiry(LocalDateTime.now().plusMinutes(RESET_EXPIRY));
        accountRepo.save(a);

        response.put("message", "Reset token generated. Use within 15 minutes.");
        response.put("resetToken", token);
        response.put("expiresIn", "15 minutes");
        response.put("nextStep", "POST /api/auth/reset-password");
        return response;
    }

    // ── RESET PASSWORD ────────────────────────────────────────────────────────
    @Override
    @Transactional
    public void resetPassword(ResetPasswordDTO dto) {
        Account a = accountRepo
                .findByResetTokenAndDeletedAtIsNull(dto.getToken().trim())
                .orElseThrow(() -> new BusinessRuleException(
                        "Invalid or expired reset token. Please request a new one."));

        if (a.getResetTokenExpiry() == null
                || LocalDateTime.now().isAfter(a.getResetTokenExpiry())) {
            a.setResetToken(null);
            a.setResetTokenExpiry(null);
            accountRepo.save(a);
            throw new BusinessRuleException(
                    "Reset token has expired. Please request a new one.");
        }

        validatePasswordStrength(dto.getNewPassword());

        if (verifyPassword(dto.getNewPassword(), a.getPasswordHash()))
            throw new BusinessRuleException(
                    "New password must be different from your current password.");

        a.setPasswordHash(hashPassword(dto.getNewPassword()));
        a.setResetToken(null);
        a.setResetTokenExpiry(null);
        a.setFailedLoginAttempts(0);
        a.setLockedUntil(null);
        accountRepo.save(a);
    }

    // ── READ ──────────────────────────────────────────────────────────────────
    @Override
    public Account getById(UUID id) {
        return accountRepo.findById(id)
                .filter(a -> a.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("Account", id));
    }

    @Override
    public Account getByEmail(String email) {
        return accountRepo.findByEmailAndDeletedAtIsNull(email)
                .orElseThrow(() -> new ResourceNotFoundException("Account", email));
    }

    @Override
    public List<Account> getAll() {
        return accountRepo.findByDeletedAtIsNullOrderByCreatedAtDesc();
    }

    @Override
    public List<Account> getByRoleId(UUID roleId) {
        return accountRepo.findByRoleIdAndDeletedAtIsNullOrderByCreatedAtDesc(roleId);
    }

    // ── UPDATE ────────────────────────────────────────────────────────────────
    @Override
    @Transactional
    public Account updateProfile(UUID id, UpdateProfileDTO dto) {
        Account a = getById(id);
        validatePhone(dto.getPhone());
        int updated = accountRepo.updateProfile(id, dto.getName().trim(),
                dto.getPhone(), dto.getLocation(), dto.getBio(), a.getRowVersion());
        if (updated == 0) throw new StaleVersionException("Account");
        return getById(id);
    }

    @Override
    @Transactional
    public Account updatePreferences(UUID id, UpdatePreferencesDTO dto) {
        Account a = getById(id);
        int updated = accountRepo.updatePreferences(id, dto.getPrefTheme(),
                dto.isPrefCompactView(), dto.getPrefDateFormat(), a.getRowVersion());
        if (updated == 0) throw new StaleVersionException("Account");
        return getById(id);
    }

    @Override
    @Transactional
    public Account updateStatus(UUID id, UpdateAccountStatusDTO dto) {
        Account a = getById(id);
        String prevStatus = a.getStatus();
        int updated = accountRepo.updateStatus(id, dto.getStatus(), a.getRowVersion());
        if (updated == 0) throw new StaleVersionException("Account");
        String auditAction = "suspended".equals(dto.getStatus()) ? "USER_SUSPENDED" : "USER_ACTIVATED";
        audit(auditAction, "account", id,
              "{\"status\":\"" + prevStatus + "\"}",
              "{\"status\":\"" + dto.getStatus() + "\"}");
        if ("suspended".equals(dto.getStatus()))
            notifHelper.push("ACCOUNT_SUSPENDED", id,
                  "Account Suspended",
                  "Your account has been suspended. Please contact support.",
                  "ACCOUNT", id);
        else
            notifHelper.push("ACCOUNT_ACTIVATED", id,
                  "Account Activated",
                  "Your account has been reactivated. Welcome back!",
                  "ACCOUNT", id);
        return getById(id);
    }

    // ── DELETE ────────────────────────────────────────────────────────────────
    @Override
    @Transactional
    public void delete(UUID id) {
        Account a = getById(id);
        accountRepo.softDelete(id, LocalDateTime.now());
        audit("USER_DELETED", "account", id,
              "{\"name\":\"" + a.getName() + "\",\"email\":\"" + a.getEmail() + "\"}",
              "{\"deletedAt\":\"now\"}");
    }

    // ── HELPER — build account entity ─────────────────────────────────────────
    private Account buildAccount(String name, String email, String password,
                                  String phone, String location, String bio,
                                  UUID roleId) {
        Account a = new Account();
        a.setRoleId(roleId);
        a.setName(name.trim());
        a.setEmail(email.trim().toLowerCase());
        a.setPhone(phone != null && !phone.isBlank() ? phone.trim() : null);
        a.setPasswordHash(hashPassword(password));
        a.setLocation(location);
        a.setBio(bio);
        a.setStatus("active");
        a.setPrefTheme("system");
        a.setPrefDateFormat("DD/MM/YYYY");
        a.setFailedLoginAttempts(0);
        return a;
    }

    // ── VALIDATION ────────────────────────────────────────────────────────────
    private void validateEmail(String email) {
        if (email == null || !EMAIL.matcher(email.trim()).matches())
            throw new BusinessRuleException("A valid email address is required.");
    }

    private void validatePhone(String phone) {
        if (phone != null && !phone.isBlank()
                && !PHONE.matcher(phone.trim()).matches())
            throw new BusinessRuleException(
                    "Phone must be a valid 10-digit Indian mobile number starting with 6-9.");
    }

    private void validatePasswordStrength(String password) {
        if (password == null || !PASSWORD_STRENGTH.matcher(password).matches())
            throw new BusinessRuleException(
                    "Password must be 8+ chars with uppercase, lowercase, " +
                    "number and special character (@$!%*?&_#^).");
    }

    // ── PASSWORD HASHING ──────────────────────────────────────────────────────
    public static String hashPassword(String plain) {
        try {
            SecureRandom rng = new SecureRandom();
            byte[] salt = new byte[16];
            rng.nextBytes(salt);
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt);
            byte[] hash = md.digest(plain.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(salt) + "$"
                 + Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new RuntimeException("Password hashing failed", e);
        }
    }

    public static boolean verifyPassword(String plain, String stored) {
        try {
            int sep = stored.indexOf('$');
            if (sep < 0) return stored.equals(plain);
            byte[] salt     = Base64.getDecoder().decode(stored.substring(0, sep));
            byte[] expected = Base64.getDecoder().decode(stored.substring(sep + 1));
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt);
            byte[] actual = md.digest(plain.getBytes(StandardCharsets.UTF_8));
            if (expected.length != actual.length) return false;
            int diff = 0;
            for (int i = 0; i < expected.length; i++) diff |= expected[i] ^ actual[i];
            return diff == 0;
        } catch (Exception e) { return false; }
    }

    // ── AUDIT HELPER ──────────────────────────────────────────────────────────
    private void audit(String action, String entityType,
                       UUID entityId, String oldValues, String newValues) {
        try {
            UUID actorId = null;
            var auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getName() != null) {
                try { actorId = UUID.fromString(auth.getName()); }
                catch (Exception ignored) {}
            }
            CreateAuditLogDTO al = new CreateAuditLogDTO();
            al.setActorId(actorId);
            al.setActorType(actorId != null ? "admin" : "system");
            al.setAction(action);
            al.setEntityType(entityType);
            al.setEntityId(entityId);
            al.setOldValues(oldValues);
            al.setNewValues(newValues);
            auditLogService.log(al);
        } catch (Exception ignored) {}
    }

}
