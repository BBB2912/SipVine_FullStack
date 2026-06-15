package com.gsips.gsips_api.security;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.gsips.gsips_api.entity.Account;

/**
 * Response body for login and register.
 * Returns accessToken, tokenType, and account details.
 * Refresh token is NOT in this body — it is set as an HttpOnly cookie by the controller.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuthResponse {

    private String accessToken;
    private String tokenType = "Bearer";
    private long expiresIn;     // seconds — tells Angular when to refresh
    private Account account;

    public AuthResponse(String accessToken, long expiresInSeconds, Account account) {
        this.accessToken = accessToken;
        this.expiresIn = expiresInSeconds;
        this.account = account;
    }

    public String getAccessToken()  { return accessToken; }
    public String getTokenType()    { return tokenType; }
    public long getExpiresIn()      { return expiresIn; }
    public Account getAccount()     { return account; }
}
