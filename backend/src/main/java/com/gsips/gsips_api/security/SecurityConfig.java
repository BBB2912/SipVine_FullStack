package com.gsips.gsips_api.security;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * GSIPS Security Configuration
 *
 * Philosophy:
 *   SecurityConfig  → answers "is this person allowed to reach this endpoint at all?"
 *   Controller      → answers "what data should this person see?"
 *
 * Four sections:
 *   1. PUBLIC       — no token needed
 *   2. TRULY ADMIN  — investor must never reach these (accounts, permissions, admin creation)
 *   3. STAFF ONLY   — certain write actions only for staff roles
 *   4. ANY AUTH     — valid JWT token — controller decides what data to return
 *
 * Role-based data filtering happens inside controllers:
 *   INVESTOR  → sees own data only
 *   MODERATOR → sees community data (posts, reports)
 *   SUPPORT   → sees all tickets
 *   ANALYST   → sees all data read-only
 *   ADMIN     → sees everything
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired private JwtFilter          jwtFilter;
    @Autowired private RateLimitFilter    rateLimitFilter;
    @Autowired private SanitizationFilter sanitizationFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(s ->
                    s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            // ── HTTP Security Headers ─────────────────────────────────────────
            .headers(h -> h
                .frameOptions(f -> f.deny())
                .xssProtection(x -> x.disable())
                .contentTypeOptions(c -> {})
                .referrerPolicy(r -> r.policy(
                        ReferrerPolicyHeaderWriter.ReferrerPolicy
                                .STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                .contentSecurityPolicy(csp -> csp.policyDirectives(
                    "default-src 'self'; script-src 'self'; " +
                    "style-src 'self' 'unsafe-inline'; " +
                    "img-src 'self' data:; frame-ancestors 'none'"
                ))
            )

            .authorizeHttpRequests(auth -> auth

                // ── SECTION 1: PUBLIC — no token needed ───────────────────────
                .requestMatchers(HttpMethod.POST, "/api/auth/register").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/refresh").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/forgot-password").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/reset-password").permitAll()
                .requestMatchers("/swagger-ui/**", "/swagger-ui.html",
                                 "/api-docs/**", "/v3/api-docs/**").permitAll()
                .requestMatchers("/actuator/health").permitAll()
                .requestMatchers("/actuator/**").denyAll()

                // ── SECTION 2: SUPER_ADMIN ONLY ───────────────────────────────
                // Investor must never reach these endpoints
                .requestMatchers(HttpMethod.POST,
                        "/api/admin/create-admin").hasRole("SUPER_ADMIN")
                .requestMatchers(HttpMethod.GET,
                        "/api/accounts").hasAnyRole("SUPER_ADMIN","ADMIN")
                // /api/accounts/me — any authenticated user can get own account
                .requestMatchers(HttpMethod.GET,
                        "/api/accounts/me").authenticated()
                .requestMatchers(HttpMethod.GET,
                        "/api/accounts/**").hasAnyRole("SUPER_ADMIN","ADMIN")
                .requestMatchers(HttpMethod.PUT,
                        "/api/accounts/{id}/status").hasAnyRole("SUPER_ADMIN","ADMIN")
                .requestMatchers(HttpMethod.DELETE,
                        "/api/accounts/{id}").hasAnyRole("SUPER_ADMIN","ADMIN")
                .requestMatchers(HttpMethod.PUT,
                        "/api/roles/**").hasRole("SUPER_ADMIN")
                .requestMatchers("/api/permissions/**").hasRole("SUPER_ADMIN")

                // ── SECTION 3: STAFF ONLY — specific write actions ────────────

                // Fund management — only admin creates/edits funds
                .requestMatchers(HttpMethod.POST,
                        "/api/funds").hasAnyRole("SUPER_ADMIN","ADMIN")
                .requestMatchers(HttpMethod.PUT,
                        "/api/funds/**").hasAnyRole("SUPER_ADMIN","ADMIN")

                // Ticket categories — only admin creates
                .requestMatchers(HttpMethod.POST,
                        "/api/ticket-categories").hasAnyRole("SUPER_ADMIN","ADMIN")

                // Tags — only admin creates
                .requestMatchers(HttpMethod.POST,
                        "/api/tags").hasRole("SUPER_ADMIN")

                // Post status — only moderator/admin can flag/remove
                .requestMatchers(HttpMethod.PUT,
                        "/api/posts/{id}/status")
                        .hasAnyRole("MODERATOR","SUPER_ADMIN","ADMIN")

                // Comment status — only moderator/admin
                .requestMatchers(HttpMethod.PUT,
                        "/api/comments/{id}/status")
                        .hasAnyRole("MODERATOR","SUPER_ADMIN","ADMIN")

                // Audit logs — analyst and admin read only
                .requestMatchers(HttpMethod.GET,
                        "/api/audit-logs/**")
                        .hasAnyRole("ANALYST","SUPER_ADMIN","ADMIN")

                // Ticket assign — only admin
                .requestMatchers(HttpMethod.PUT,
                        "/api/tickets/{id}/assign")
                        .hasAnyRole("SUPPORT_AGENT","SUPER_ADMIN","ADMIN")

                // Post reports review — only moderator/admin
                .requestMatchers(HttpMethod.PUT,
                        "/api/reports/{id}/review")
                        .hasAnyRole("MODERATOR","SUPER_ADMIN","ADMIN")

                // ── SECTION 4: ANY VALID TOKEN ────────────────────────────────
                // Role-based DATA filtering is done inside each controller.
                //
                // INVESTOR  → sees own data only
                // MODERATOR → sees community data
                // SUPPORT   → sees all tickets
                // ANALYST   → sees all data read-only
                // ADMIN     → sees everything
                .anyRequest().authenticated()
            )

            .addFilterBefore(rateLimitFilter,    UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(sanitizationFilter, RateLimitFilter.class)
            .addFilterBefore(jwtFilter,          UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(
                "http://localhost:4200",
                "http://localhost:3000"));
        config.setAllowedMethods(List.of("GET","POST","PUT","DELETE","OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization","Content-Type","Accept"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
            .addSecurityItem(new SecurityRequirement().addList("Bearer Auth"))
            .components(new Components()
                .addSecuritySchemes("Bearer Auth", new SecurityScheme()
                    .name("Bearer Auth")
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")
                    .description(
                        "1. Login via POST /api/auth/login\n" +
                        "2. Copy the accessToken from response\n" +
                        "3. Paste here as: Bearer <token>\n\n" +
                        "Roles: INVESTOR | MODERATOR | SUPPORT_AGENT | ANALYST | SUPER_ADMIN\n" +
                        "Each role sees different data from the same endpoints."
                    )));
    }
}
