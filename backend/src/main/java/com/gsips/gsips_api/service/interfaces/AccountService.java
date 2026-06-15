package com.gsips.gsips_api.service.interfaces;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.Account;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface AccountService {

    // ── AUTH ──────────────────────────────────────────────────────────────────
    Account register(RegisterRequestDTO dto);
    Account login(LoginRequestDTO dto);
    Map<String, String> forgotPassword(ForgotPasswordDTO dto);
    void resetPassword(ResetPasswordDTO dto);

    // ── ADMIN CREATION — SUPER_ADMIN ONLY ────────────────────────────────────
    Account createAdmin(CreateAdminDTO dto);

    // ── READ ──────────────────────────────────────────────────────────────────
    Account getById(UUID id);
    Account getByEmail(String email);
    List<Account> getAll();
    List<Account> getByRoleId(UUID roleId);

    // ── UPDATE ────────────────────────────────────────────────────────────────
    Account updateProfile(UUID id, UpdateProfileDTO dto);
    Account updatePreferences(UUID id, UpdatePreferencesDTO dto);
    Account updateStatus(UUID id, UpdateAccountStatusDTO dto);

    // ── DELETE ────────────────────────────────────────────────────────────────
    void delete(UUID id);
}
