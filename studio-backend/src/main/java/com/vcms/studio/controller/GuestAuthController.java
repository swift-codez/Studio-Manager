package com.vcms.studio.controller;

import com.vcms.studio.dto.guest.*;
import com.vcms.studio.service.GuestAuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@CrossOrigin(origins = "http://localhost:3000", allowCredentials = "true")
@RestController
@RequestMapping("/api/auth/guest")
public class GuestAuthController {

    private final GuestAuthService service;

    public GuestAuthController(GuestAuthService service) {
        this.service = service;
    }

    // ── Step 1: request OTP ─────────────────────────────────────────────────
    @PostMapping("/request-otp")
    public ResponseEntity<?> requestOtp(@RequestBody GuestOtpRequest req) {
        return service.requestOtp(req);
    }

    // ── Step 2: verify OTP → gallery opens ──────────────────────────────────
    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyOtp(@RequestBody GuestVerifyOtpRequest req,
                                        HttpServletResponse response) {
        return service.verifyOtp(req, response);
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
