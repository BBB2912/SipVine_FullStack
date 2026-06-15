package com.gsips.gsips_api.security;

import java.util.UUID;

/**
 * Holds decoded JWT payload — attached to Spring Security Authentication object.
 *
 * Access in any controller that extends BaseController:
 *   UUID accountId = getAccountId(auth);
 *   String roleName = getRoleName(auth);  // e.g. "INVESTOR", "SUPER_ADMIN"
 *
 * Or directly:
 *   JwtDetails details = (JwtDetails) auth.getDetails();
 */
public class JwtDetails {

    private final UUID   accountId;
    private final String email;
    private final UUID   roleId;
    private final String roleName; // e.g. INVESTOR, SUPER_ADMIN, MODERATOR

    public JwtDetails(UUID accountId, String email, UUID roleId, String roleName) {
        this.accountId = accountId;
        this.email     = email;
        this.roleId    = roleId;
        this.roleName  = roleName;
    }

    public UUID   getAccountId() { return accountId; }
    public String getEmail()     { return email;     }
    public UUID   getRoleId()    { return roleId;    }
    public String getRoleName()  { return roleName;  }

    // Convenience helpers
    public boolean isInvestor()    { return "INVESTOR".equals(roleName); }
    public boolean isAdmin()       { return "SUPER_ADMIN".equals(roleName); }
    public boolean isModerator()   { return "MODERATOR".equals(roleName); }
    public boolean isSupportAgent(){ return "SUPPORT_AGENT".equals(roleName); }
    public boolean isAnalyst()     { return "ANALYST".equals(roleName); }
}
