package com.gsips.gsips_api.controller;

import com.gsips.gsips_api.security.JwtDetails;
import org.springframework.security.core.Authentication;
import java.util.UUID;

/**
 * Base controller for all controllers that need JWT-extracted user info.
 * Eliminates BOLA/IDOR vulnerabilities — accountId and roleName are
 * extracted from the validated JWT, NOT from client input.
 */
public abstract class BaseController {

    /** Logged-in user's accountId from JWT */
    protected UUID getAccountId(Authentication auth) {
        return getDetails(auth).getAccountId();
    }

    /** Logged-in user's email from JWT */
    protected String getEmail(Authentication auth) {
        return getDetails(auth).getEmail();
    }

    /** Logged-in user's roleId from JWT */
    protected UUID getRoleId(Authentication auth) {
        return getDetails(auth).getRoleId();
    }

    /**
     * Logged-in user's role name from JWT.
     * e.g. "INVESTOR", "SUPER_ADMIN", "MODERATOR", "SUPPORT_AGENT", "ANALYST"
     */
    protected String getRoleName(Authentication auth) {
        return getDetails(auth).getRoleName();
    }

    /** True if logged-in user is a super_admin */
    protected boolean isAdmin(Authentication auth) {
        return getDetails(auth).isAdmin();
    }

    /** True if logged-in user is an investor */
    protected boolean isInvestor(Authentication auth) {
        return getDetails(auth).isInvestor();
    }

    private JwtDetails getDetails(Authentication auth) {
        return (JwtDetails) auth.getDetails();
    }
}
