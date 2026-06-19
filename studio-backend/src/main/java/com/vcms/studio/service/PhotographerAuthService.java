package com.vcms.studio.service;

import com.vcms.studio.dto.photographer.*;
import com.vcms.studio.entity.DeviceToken;
import com.vcms.studio.entity.OtpVerification;
import com.vcms.studio.entity.Photographer;
import com.vcms.studio.entity.PhotographerProfile;
import com.vcms.studio.enums.ActorType;
import com.vcms.studio.enums.OtpType;
import com.vcms.studio.repository.DeviceTokenRepository;
import com.vcms.studio.repository.OtpVerificationRepository;
import com.vcms.studio.repository.PhotographerRepository;
import com.vcms.studio.repository.ProfileRepository;
import com.vcms.studio.security.JWTService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PhotographerAuthService {

    @Value("${cookie.secure:false}")
    private boolean cookieSecure;

    // ── Rate limiting for login attempts ──────────────────────────────────────
    private final ConcurrentHashMap<String, long[]> loginAttempts = new ConcurrentHashMap<>();
    private static final int  MAX_LOGIN_ATTEMPTS = 5;
    private static final long LOGIN_WINDOW_MS    = 15 * 60 * 1000L;

    private final PhotographerRepository   photographerRepo;
    private final ProfileRepository        profileRepo;
    private final DeviceTokenRepository    deviceTokenRepo;
    private final OtpVerificationRepository otpVerificationRepo;
    private final OtpService               otpService;
    private final JWTService               jwtService;
    private final PasswordEncoder          encoder;
    private final AuthenticationManager    authManager;

    public PhotographerAuthService(
            PhotographerRepository photographerRepo,
            ProfileRepository profileRepo,
            DeviceTokenRepository deviceTokenRepo,
            OtpVerificationRepository otpVerificationRepo,
            OtpService otpService,
            JWTService jwtService,
            PasswordEncoder encoder,
            AuthenticationManager authManager) {
        this.photographerRepo    = photographerRepo;
        this.profileRepo         = profileRepo;
        this.deviceTokenRepo     = deviceTokenRepo;
        this.otpVerificationRepo = otpVerificationRepo;
        this.otpService          = otpService;
        this.jwtService          = jwtService;
        this.encoder             = encoder;
        this.authManager         = authManager;
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  SIGNUP — Step 1: request OTP
    // ══════════════════════════════════════════════════════════════════════════

    public ResponseEntity<?> requestSignupOtp(PhotographerOtpRequest req) {
        // Reject if phone already registered
        if (photographerRepo.findByPhoneNumber(req.phoneNumber).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(error("Phone number is already registered."));
        }
        try {
            otpService.sendPhotographerSignupOtp(req.phoneNumber);
            return ResponseEntity.ok(Map.of("message", "OTP sent."));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(error(e.getMessage()));
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  SIGNUP — Step 2: verify OTP → return short-lived signupToken
    // ══════════════════════════════════════════════════════════════════════════

    public ResponseEntity<?> verifySignupOtp(PhotographerVerifyOtpRequest req) {
        try {
            // Verify (sets verifiedAt) — does NOT consume yet
            otpService.verifyPhotographerSignupOtp(req.phoneNumber, req.otp);
            String signupToken = jwtService.generateSignupToken(req.phoneNumber);
            return ResponseEntity.ok(Map.of("signupToken", signupToken));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error(e.getMessage()));
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  SIGNUP — Step 3: complete with username + password
    // ══════════════════════════════════════════════════════════════════════════

    @Transactional
    public ResponseEntity<?> completeSignup(PhotographerCompleteSignupRequest req,
                                             HttpServletResponse response) {
        // Validate signup token
        String role;
        String phoneNumber;
        try {
            role        = jwtService.extractRole(req.signupToken);
            phoneNumber = jwtService.extractActorId(req.signupToken); // sub = phoneNumber for signup tokens
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error("Invalid or expired signup token."));
        }

        if (!"PHOTOGRAPHER_SIGNUP_PENDING".equals(role)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error("Invalid signup token."));
        }

        // Username must be unique
        if (photographerRepo.findByUsername(req.username).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(error("Username is already taken."));
        }

        // Fetch the most recent verified-but-not-yet-consumed OTP for this phone.
        // The signupToken (issued after OTP verification in step 2) is proof of OTP success —
        // no need to re-verify the OTP here.
        OtpVerification otp = otpVerificationRepo
                .findLatestVerifiedUnconsumed(phoneNumber, OtpType.PHOTOGRAPHER_SIGNUP)
                .orElse(null);

        // Create Photographer
        Photographer photographer = new Photographer();
        photographer.setUsername(req.username);
        photographer.setPasswordHash(encoder.encode(req.password));
        photographer.setPhoneNumber(phoneNumber);
        photographer.setPhoneVerified(true);
        Photographer saved = photographerRepo.save(photographer);

        // Create default profile
        PhotographerProfile profile = new PhotographerProfile();
        profile.setPhotographer(saved);
        profileRepo.save(profile);

        // Consume OTP if we have it
        if (otp != null) {
            otpService.consume(otp);
        }

        // Issue access token + device token
        String accessToken = jwtService.generatePhotographerAccessToken(saved.getId(), saved.getUsername());
        issueDeviceTokenCookie(response, saved.getId(), ActorType.PHOTOGRAPHER,
                jwtService.photographerDeviceTtlMs());

        return ResponseEntity.ok(new PhotographerLoginResponse(accessToken, saved.getId()));
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  LOGIN
    // ══════════════════════════════════════════════════════════════════════════

    @Transactional
    public ResponseEntity<?> login(PhotographerLoginRequest req,
                                   HttpServletRequest httpRequest,
                                   HttpServletResponse httpResponse) {
        String ip = getClientIp(httpRequest);

        if (isLoginRateLimited(ip)) {
            long retryAfter = loginRetryAfterSeconds(ip);
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header("Retry-After", String.valueOf(retryAfter))
                    .body(error("Too many login attempts. Try again in " + (retryAfter / 60) + " minutes."));
        }

        try {
            authManager.authenticate(
                    new UsernamePasswordAuthenticationToken(req.username, req.password));
        } catch (BadCredentialsException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error("Wrong username or password."));
        }

        clearLoginRateLimit(ip);

        Photographer photographer = photographerRepo.findByUsername(req.username)
                .orElseThrow(() -> new RuntimeException("Photographer not found"));

        String accessToken = jwtService.generatePhotographerAccessToken(
                photographer.getId(), photographer.getUsername());

        // Rotate device token
        deviceTokenRepo.deleteByActorIdAndActorType(photographer.getId(), ActorType.PHOTOGRAPHER);
        issueDeviceTokenCookie(httpResponse, photographer.getId(), ActorType.PHOTOGRAPHER,
                jwtService.photographerDeviceTtlMs());

        return ResponseEntity.ok(new PhotographerLoginResponse(accessToken, photographer.getId()));
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  REFRESH
    // ══════════════════════════════════════════════════════════════════════════

    public ResponseEntity<?> refresh(HttpServletRequest request) {
        String tokenValue = extractDeviceTokenFromCookie(request);
        if (tokenValue == null) {
            return ResponseEntity.status(401).body(error("Missing device token."));
        }

        DeviceToken dt = deviceTokenRepo.findByToken(tokenValue).orElse(null);
        if (dt == null || dt.isExpired() || dt.getActorType() != ActorType.PHOTOGRAPHER) {
            return ResponseEntity.status(401).body(error("Invalid or expired device token."));
        }

        Photographer photographer = photographerRepo.findById(dt.getActorId())
                .orElseThrow(() -> new RuntimeException("Photographer not found"));

        String newAccessToken = jwtService.generatePhotographerAccessToken(
                photographer.getId(), photographer.getUsername());

        return ResponseEntity.ok(Map.of("accessToken", newAccessToken));
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  LOGOUT
    // ══════════════════════════════════════════════════════════════════════════

    public ResponseEntity<?> logout(HttpServletRequest request, HttpServletResponse response) {
        String tokenValue = extractDeviceTokenFromCookie(request);
        if (tokenValue != null) {
            deviceTokenRepo.findByToken(tokenValue)
                    .ifPresent(deviceTokenRepo::delete);
        }
        clearDeviceTokenCookie(response);
        return ResponseEntity.ok(Map.of("message", "Logged out."));
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  COOKIE HELPERS
    // ══════════════════════════════════════════════════════════════════════════

    private void issueDeviceTokenCookie(HttpServletResponse response,
                                         java.util.UUID actorId,
                                         ActorType actorType,
                                         long ttlMs) {
        String tokenValue = jwtService.generateDeviceTokenValue();
        long   ttlSeconds = ttlMs / 1000;

        DeviceToken dt = new DeviceToken();
        dt.setActorType(actorType);
        dt.setActorId(actorId);
        dt.setToken(tokenValue);
        dt.setExpiresAt(LocalDateTime.now().plusSeconds(ttlSeconds));
        deviceTokenRepo.save(dt);

        String secureFlag = cookieSecure ? "; Secure" : "";
        response.addHeader("Set-Cookie",
                String.format("deviceToken=%s; Max-Age=%d; Path=/api/auth/photographer; HttpOnly%s; SameSite=Strict",
                        tokenValue, ttlSeconds, secureFlag));
    }

    private void clearDeviceTokenCookie(HttpServletResponse response) {
        String secureFlag = cookieSecure ? "; Secure" : "";
        response.addHeader("Set-Cookie",
                "deviceToken=; Max-Age=0; Path=/api/auth/photographer; HttpOnly" + secureFlag + "; SameSite=Strict");
    }

    private String extractDeviceTokenFromCookie(HttpServletRequest request) {
        if (request.getCookies() == null) return null;
        return Arrays.stream(request.getCookies())
                .filter(c -> "deviceToken".equals(c.getName()))
                .map(jakarta.servlet.http.Cookie::getValue)
                .findFirst()
                .orElse(null);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  LOGIN RATE LIMIT HELPERS
    // ══════════════════════════════════════════════════════════════════════════

    private String getClientIp(HttpServletRequest req) {
        String forwarded = req.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) return forwarded.split(",")[0].trim();
        return req.getRemoteAddr();
    }

    private boolean isLoginRateLimited(String ip) {
        long now = System.currentTimeMillis();
        loginAttempts.compute(ip, (k, v) -> {
            if (v == null || now - v[1] > LOGIN_WINDOW_MS) return new long[]{1, now};
            v[0]++;
            return v;
        });
        return loginAttempts.get(ip)[0] > MAX_LOGIN_ATTEMPTS;
    }

    private long loginRetryAfterSeconds(String ip) {
        long[] s = loginAttempts.get(ip);
        if (s == null) return 0;
        return Math.max(0, (LOGIN_WINDOW_MS - (System.currentTimeMillis() - s[1])) / 1000);
    }

    private void clearLoginRateLimit(String ip) {
        loginAttempts.remove(ip);
    }

    private Map<String, String> error(String msg) {
        return Map.of("error", msg);
    }
}
