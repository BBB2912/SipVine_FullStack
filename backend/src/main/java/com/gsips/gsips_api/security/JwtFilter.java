package com.gsips.gsips_api.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Runs once per request — before controllers.
 *
 * Security checks:
 * 1. Authorization header present and starts with "Bearer "
 * 2. Token signature valid and not expired
 * 3. Token type is "access" (not refresh token)
 * 4. Token not blacklisted (user has not logged out)
 *
 * Sets Spring Security authority as "ROLE_<ROLENAME>"
 * e.g. ROLE_INVESTOR, ROLE_SUPER_ADMIN, ROLE_MODERATOR
 *
 * SecurityConfig uses hasRole("SUPER_ADMIN") which matches "ROLE_SUPER_ADMIN"
 */
@Component
public class JwtFilter extends OncePerRequestFilter {

    @Autowired private JwtUtil jwtUtil;
    @Autowired private TokenBlacklistService blacklistService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);

            if (jwtUtil.isValid(token)
                    && jwtUtil.isAccessToken(token)
                    && !blacklistService.isBlacklisted(token)) {

                String roleName = jwtUtil.extractRoleName(token); // e.g. "SUPER_ADMIN"

                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(
                                jwtUtil.extractAccountId(token).toString(),
                                null,
                                // Spring hasRole("SUPER_ADMIN") needs "ROLE_SUPER_ADMIN"
                                List.of(new SimpleGrantedAuthority("ROLE_" + roleName))
                        );

                auth.setDetails(new JwtDetails(
                        jwtUtil.extractAccountId(token),
                        jwtUtil.extractEmail(token),
                        jwtUtil.extractRoleId(token),
                        roleName
                ));

                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }

        filterChain.doFilter(request, response);
    }
}
