package com.vcms.studio.controller;

import com.vcms.studio.dto.photographer.*;
import com.vcms.studio.service.PhotographerAuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@CrossOrigin(origins = "http://localhost:3000", allowCredentials = "true")
@RestController
@RequestMapping("/api/auth/photographer")
public class PhotographerAuthController {

    private final PhotographerAuthService service;

    public PhotographerAuthController(PhotographerAuthService service) {
        this.service = service;
    }

    // ── Signup Step 1: request OTP ──────────────────────────────────────────
    @PostMapping("/signup/request-otp")
    public ResponseEntity<?> requestOtp(@RequestBody PhotographerOtpRequest req) {
        return service.requestSignupOtp(req);
    }

    // ── Signup Step 2: verify OTP → get signupToken ─────────────────────────
    @PostMapping("/signup/verify-otp")
    public ResponseEntity<?> verifyOtp(@RequestBody PhotographerVerifyOtpRequest req) {
        return service.verifySignupOtp(req);
    }

    // ── Signup Step 3: complete with username + password ────────────────────
    @PostMapping("/signup/complete")
    public ResponseEntity<?> completeSignup(@RequestBody PhotographerCompleteSignupRequest req,
                                             HttpServletResponse response) {
        return service.completeSignup(req, response);
    }

    // ── Login ───────────────────────────────────────────────────────────────
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody PhotographerLoginRequest req,
                                    HttpServletRequest httpRequest,
                                    HttpServletResponse httpResponse) {
        return service.login(req, httpRequest, httpResponse);
    }

    // ── Refresh ─────────────────────────────────────────────────────────────
    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(HttpServletRequest request) {
        return service.refresh(request);
    }

    // ── Logout ──────────────────────────────────────────────────────────────
    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletRequest request,
                                     HttpServletResponse response) {
        return service.logout(request, response);
    }
}
