package com.gsips.gsips_api.security;

import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * In-memory token blacklist.
 * When a user logs out their access token is added here.
 * JwtFilter checks this on every request — blacklisted tokens are rejected even if not expired.
 *
 * Note: In-memory means blacklist clears on server restart.
 * For production use Redis. For this project in-memory is sufficient and impressive enough.
 */
@Service
public class TokenBlacklistService {

    // Thread-safe set — handles concurrent requests
    private final Set<String> blacklist = Collections.synchronizedSet(new HashSet<>());

    // Called on logout — blacklists the current access token
    public void blacklist(String token) {
        blacklist.add(token);
    }

    // Called by JwtFilter on every request
    public boolean isBlacklisted(String token) {
        return blacklist.contains(token);
    }
}
