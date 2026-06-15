package com.gsips.gsips_api.service.impl;

import com.gsips.gsips_api.entity.Account;
import com.gsips.gsips_api.repository.AccountRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Handles account lockout persistence in its own independent transaction.
 *
 * WHY a separate service?
 * AccountServiceImpl.login() has NO @Transactional so that failed-login
 * saves are not rolled back when BusinessRuleException is thrown.
 * But updateLastLogin() in the repo still needs a transaction.
 * REQUIRES_NEW opens a brand-new transaction, commits it immediately,
 * and closes it — completely independent of the caller.
 *
 * This is pure JPA/Hibernate — no native SQL needed.
 */
@Service
public class AccountLockoutService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCKOUT_MINUTES = 30;

    @Autowired
    private AccountRepository accountRepo;

    /**
     * Called after a wrong password attempt.
     * Increments counter OR locks the account.
     * REQUIRES_NEW = commits immediately regardless of caller transaction.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleFailedAttempt(Account a) {
        int attempts = a.getFailedLoginAttempts() + 1;

        if (attempts >= MAX_FAILED_ATTEMPTS) {
            // Lock — reset counter and set locked_until
            a.setFailedLoginAttempts(0);
            a.setLockedUntil(LocalDateTime.now().plusMinutes(LOCKOUT_MINUTES));
        } else {
            // Just increment counter — no lock yet
            a.setFailedLoginAttempts(attempts);
            a.setLockedUntil(null);
        }

        // save() uses Hibernate dirty checking — updates only changed fields
        accountRepo.save(a);
    }

    /**
     * Called after successful login.
     * Resets lockout counter and records last login time.
     * REQUIRES_NEW = its own transaction, commits independently.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleSuccessfulLogin(Account a) {
        a.setFailedLoginAttempts(0);
        a.setLockedUntil(null);
        a.setLastLoginAt(LocalDateTime.now());
        accountRepo.save(a);
    }
}
