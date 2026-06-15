package com.gsips.gsips_api.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Rate limiting filter for authentication endpoints.
 * Allows maximum 5 login attempts per IP address per minute.
 * Exceeding the limit returns 429 Too Many Requests.
 *
 * Protects against:
 * - Brute force password attacks
 * - Credential stuffing attacks
 * - Automated bot registration spam
 *
 * No external dependency needed — pure Java in-memory implementation.
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final int MAX_ATTEMPTS = 5;
    private static final long WINDOW_MS = 60_000; // 1 minute window

    // Map of IP -> [attemptCount, windowStartTime]
    private final Map<String, long[]> attemptMap = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();

        // Only rate-limit authentication endpoints
        boolean isAuthEndpoint = path.equals("/api/auth/login")
                || path.equals("/api/auth/register")
                || path.equals("/api/auth/refresh");

        if (isAuthEndpoint) {
            String ip = getClientIp(request);
            if (isRateLimited(ip)) {
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                response.setContentType("application/json");
                response.getWriter().write(
                    "{\"status\":429,\"error\":\"Too Many Requests\"," +
                    "\"message\":\"Too many attempts. Please wait 1 minute before trying again.\"}"
                );
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private boolean isRateLimited(String ip) {
        long now = Instant.now().toEpochMilli();
        long[] data = attemptMap.compute(ip, (key, existing) -> {
            if (existing == null || now - existing[1] > WINDOW_MS) {
                // New window
                return new long[]{1, now};
            }
            existing[0]++;
            return existing;
        });
        return data[0] > MAX_ATTEMPTS;
    }

    private String getClientIp(HttpServletRequest request) {
        // Check for proxy headers first (TCS network may use a proxy)
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        return request.getRemoteAddr();
    }
}
