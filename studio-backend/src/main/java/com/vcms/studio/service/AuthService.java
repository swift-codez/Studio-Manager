package com.vcms.studio.service;

import com.vcms.studio.dto.*;
import com.vcms.studio.entity.Photographer;
import com.vcms.studio.entity.PhotographerProfile;
import com.vcms.studio.entity.RefreshToken;
import com.vcms.studio.repository.PhotographerRepository;
import com.vcms.studio.repository.ProfileRepository;
import com.vcms.studio.repository.RefreshTokenRepository;
import com.vcms.studio.security.JWTService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class AuthService {

    private final PhotographerRepository repo;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authManager;
    private final ProfileRepository profileRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JWTService jwtService;

    // --- Rate limiting state ---
    // Key: IP address, Value: [attemptCount, windowStartMillis]
    private final ConcurrentHashMap<String, long[]> loginAttempts = new ConcurrentHashMap<>();
    private static final int MAX_ATTEMPTS = 5;
    private static final long WINDOW_MS = 15 * 60 * 1000L; // 15 minutes

    public AuthService(
            PhotographerRepository repo,
            PasswordEncoder encoder,
            AuthenticationManager authManager,
            ProfileRepository profileRepository,
            RefreshTokenRepository refreshTokenRepository,
            JWTService jwtService) {
        this.repo = repo;
        this.encoder = encoder;
        this.authManager = authManager;
        this.profileRepository = profileRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtService = jwtService;
    }

    // ─── Helpers ────────────────────────────────────────────────────────────────

    private String getClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private boolean isRateLimited(String ip) {
        long now = System.currentTimeMillis();
        loginAttempts.compute(ip, (key, val) -> {
            if (val == null || now - val[1] > WINDOW_MS) {
                return new long[]{1, now}; // fresh window
            }
            val[0]++;
            return val;
        });
        long[] state = loginAttempts.get(ip);
        return state[0] > MAX_ATTEMPTS;
    }

    private long getRetryAfterSeconds(String ip) {
        long[] state = loginAttempts.get(ip);
        if (state == null) return 0;
        long elapsed = System.currentTimeMillis() - state[1];
        return Math.max(0, (WINDOW_MS - elapsed) / 1000);
    }

    private void clearRateLimit(String ip) {
        loginAttempts.remove(ip);
    }

    private void setRefreshCookie(HttpServletResponse response, String token) {
        Cookie cookie = new Cookie("refreshToken", token);
        cookie.setHttpOnly(true);
        cookie.setSecure(true);       // set to false in local dev if not using HTTPS
        cookie.setPath("/api/auth/refresh");
        cookie.setMaxAge(7 * 24 * 60 * 60); // 7 days in seconds
        // SameSite must be set via header — Cookie API doesn't support it directly
        response.addHeader("Set-Cookie",
                String.format("refreshToken=%s; Max-Age=%d; Path=/api/auth/refresh; HttpOnly; Secure; SameSite=Strict",
                        token, 7 * 24 * 60 * 60));
    }

    private void clearRefreshCookie(HttpServletResponse response) {
        response.addHeader("Set-Cookie",
                "refreshToken=; Max-Age=0; Path=/api/auth/refresh; HttpOnly; Secure; SameSite=Strict");
    }

    private String extractRefreshTokenFromCookie(HttpServletRequest request) {
        if (request.getCookies() == null) return null;
        return Arrays.stream(request.getCookies())
                .filter(c -> "refreshToken".equals(c.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);
    }

    // ─── Endpoints ──────────────────────────────────────────────────────────────

    public Photographer signup(SignupRequest request) {
        Photographer p = new Photographer();
        p.setName(request.name);
        p.setEmail(request.email);
        p.setPasswordHash(encoder.encode(request.password));

        Photographer saved = repo.save(p);

        PhotographerProfile profile = new PhotographerProfile();
        profile.setPhotographer(saved);
        profileRepository.save(profile);

        return saved;
    }

    @Transactional
    public ResponseEntity<?> login(LoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        String ip = getClientIp(httpRequest);

        // Rate limit check
        if (isRateLimited(ip)) {
            long retryAfter = getRetryAfterSeconds(ip);
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header("Retry-After", String.valueOf(retryAfter))
                    .body(new ErrorResponse(
                            "Too many login attempts. Try again in " + (retryAfter / 60) + " minutes."
                    ));
        }

        try {
            authManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getEmail(),
                            request.getPassword()
                    )
            );

            // Successful login — clear rate limit for this IP
            clearRateLimit(ip);

            String accessToken = jwtService.generateToken(request.getEmail());
            String refreshToken = jwtService.generateRefreshToken(request.getEmail());

            Photographer photographer = repo.findByEmail(request.getEmail())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Rotate: delete any old refresh tokens for this user
            refreshTokenRepository.deleteByPhotographer(photographer);

            // Save new refresh token
            RefreshToken rt = new RefreshToken();
            rt.setPhotographer(photographer);
            rt.setToken(refreshToken);
            rt.setExpiresAt(LocalDateTime.now().plusDays(7));
            refreshTokenRepository.save(rt);

            // Set refresh token as httpOnly cookie — not in response body
            setRefreshCookie(httpResponse, refreshToken);

            System.out.println("Returning loginResponse: accessToken=" + accessToken + " photographerId=" + photographer.getId());

            // Return only accessToken and photographerId in body
            return ResponseEntity.ok(new LoginResponse(accessToken, photographer.getId()));

        } catch (BadCredentialsException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse("Wrong email or password"));
        }
    }

    public ResponseEntity<?> refreshToken(HttpServletRequest request) {
        String refreshToken = extractRefreshTokenFromCookie(request);

        if (refreshToken == null) {
            return ResponseEntity.status(401).body(new ErrorResponse("Missing refresh token"));
        }

        Optional<RefreshToken> rt = refreshTokenRepository.findByToken(refreshToken);

        if (rt.isEmpty() || rt.get().isExpired()) {
            return ResponseEntity.status(401).body(new ErrorResponse("Invalid or expired refresh token"));
        }

        String email = rt.get().getPhotographer().getEmail();
        String newAccessToken = jwtService.generateToken(email);

        Map<String, Object> response = new HashMap<>();
        response.put("accessToken", newAccessToken);

        return ResponseEntity.ok(response);
    }

    public ResponseEntity<?> logout(HttpServletRequest request, HttpServletResponse response) {
        String refreshToken = extractRefreshTokenFromCookie(request);

        if (refreshToken != null) {
            refreshTokenRepository.findByToken(refreshToken)
                    .ifPresent(refreshTokenRepository::delete);
        }

        clearRefreshCookie(response);
        return ResponseEntity.ok(new ErrorResponse("Logged out successfully"));
    }
}