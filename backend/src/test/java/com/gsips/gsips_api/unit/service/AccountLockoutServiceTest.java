package com.gsips.gsips_api.unit.service;

import com.gsips.gsips_api.entity.Account;
import com.gsips.gsips_api.repository.AccountRepository;
import com.gsips.gsips_api.service.impl.AccountLockoutService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AccountLockoutService — Brute Force Protection")
class AccountLockoutServiceTest {

    @Mock AccountRepository accountRepo;
    @InjectMocks AccountLockoutService lockoutService;

    private Account account;

    @BeforeEach
    void setUp() {
        account = new Account();
        account.setId(UUID.randomUUID());
        account.setEmail("test@gsips.com");
        account.setFailedLoginAttempts(0);
    }

    @Test @DisplayName("1st failed attempt — counter = 1, no lock")
    void failed_first() {
        when(accountRepo.save(any())).thenReturn(account);
        lockoutService.handleFailedAttempt(account);
        assertThat(account.getFailedLoginAttempts()).isEqualTo(1);
        assertThat(account.getLockedUntil()).isNull();
    }

    @Test @DisplayName("4th failed attempt — counter = 4, no lock")
    void failed_fourth() {
        account.setFailedLoginAttempts(3);
        when(accountRepo.save(any())).thenReturn(account);
        lockoutService.handleFailedAttempt(account);
        assertThat(account.getFailedLoginAttempts()).isEqualTo(4);
        assertThat(account.getLockedUntil()).isNull();
    }

    @Test @DisplayName("5th failed attempt — account locked for 30 minutes")
    void failed_fifth_locks() {
        account.setFailedLoginAttempts(4);
        when(accountRepo.save(any())).thenReturn(account);
        lockoutService.handleFailedAttempt(account);
        assertThat(account.getLockedUntil()).isNotNull();
        assertThat(account.getLockedUntil()).isAfter(LocalDateTime.now().plusMinutes(25));
        assertThat(account.getFailedLoginAttempts()).isEqualTo(0);
    }

    @Test @DisplayName("successful login — resets failed attempts and lock")
    void success_resetsLock() {
        account.setFailedLoginAttempts(3);
        account.setLockedUntil(LocalDateTime.now().plusMinutes(20));
        when(accountRepo.save(any())).thenReturn(account);
        lockoutService.handleSuccessfulLogin(account);
        assertThat(account.getFailedLoginAttempts()).isEqualTo(0);
        assertThat(account.getLockedUntil()).isNull();
    }

    @Test @DisplayName("successful login — sets lastLoginAt")
    void success_setsLastLogin() {
        when(accountRepo.save(any())).thenReturn(account);
        lockoutService.handleSuccessfulLogin(account);
        assertThat(account.getLastLoginAt()).isNotNull();
    }

    @Test @DisplayName("failed attempt — saves to repository")
    void failed_saves() {
        when(accountRepo.save(any())).thenReturn(account);
        lockoutService.handleFailedAttempt(account);
        verify(accountRepo, times(1)).save(account);
    }
}
