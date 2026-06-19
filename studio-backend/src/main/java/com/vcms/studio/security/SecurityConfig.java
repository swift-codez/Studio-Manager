package com.vcms.studio.security;

import com.vcms.studio.filter.JWTFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JWTFilter jwtFilter;

    public SecurityConfig(JWTFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        return http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .httpBasic(httpBasic -> httpBasic.disable())
                .authorizeHttpRequests(auth -> auth

                        // ── CORS preflights — must be first, always permitted ──────────────
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // ── Public auth endpoints (no token required) ──────────────────────
                        .requestMatchers("/api/auth/**").permitAll()

                        // ── Public read endpoints ──────────────────────────────────────────
                        .requestMatchers("/api/public/**").permitAll()

                        // ── OAuth / Drive handshake (no user token) ────────────────────────
                        .requestMatchers(
                                "/api/drive/connect",
                                "/api/drive/status",
                                "/api/drive/callback"
                        ).permitAll()

                        // ── Public gallery — token-secured in service layer, no JWT needed ──
                        // Clients access shared gallery links; the URL token is validated
                        // inside the service. No Spring Security role check required.
                        .requestMatchers("/api/selections/**").permitAll()

                        // ── Folder reads are public (shared gallery links use folder IDs) ──
                        // Writes (POST/PUT/DELETE) still require ROLE_PHOTOGRAPHER below.
                        .requestMatchers(HttpMethod.GET, "/api/folders/**").permitAll()

                        // ── Folder writes — ROLE_PHOTOGRAPHER only ─────────────────────────
                        .requestMatchers("/api/folders/**").hasRole("PHOTOGRAPHER")

                        // ── Everything else requires ROLE_PHOTOGRAPHER ─────────────────────
                        .anyRequest().hasRole("PHOTOGRAPHER")
                )

                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)

                .build();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
