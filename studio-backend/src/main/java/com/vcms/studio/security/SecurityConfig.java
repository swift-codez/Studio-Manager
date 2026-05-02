package com.vcms.studio.security;

import com.vcms.studio.filter.JWTFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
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
                .httpBasic(Customizer.withDefaults())
                .authorizeHttpRequests(auth -> auth

                        // AUTH
                        .requestMatchers(
                                "/api/auth/**"
                        ).permitAll()

                        // PUBLIC CLIENT LINKS
                        .requestMatchers(
                                "/api/public/**"
                        ).permitAll()

                          // SELECTION
                        .requestMatchers(
                                "/api/selections/**"
                        ).permitAll()

                        .requestMatchers(
                                "/api/folders/**"
                        ).permitAll()
                         .requestMatchers("/api/auth/**",
                                "/api/drive/connect",
                                "/api/drive/status",
                                "/api/drive/callback").permitAll()

                        // EVERYTHING ELSE NEEDS LOGIN
                        .anyRequest().authenticated()
                )

                // IMPORTANT → NO SESSION
                .sessionManagement(
                        session -> session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                // JWT FILTER
                .addFilterBefore(
                        jwtFilter,
                        UsernamePasswordAuthenticationFilter.class
                )

                // DISABLE BASIC LOGIN POPUP
                .httpBasic(httpBasic -> httpBasic.disable())

                .build();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config
    ) throws Exception {
        return config.getAuthenticationManager();
    }
}

