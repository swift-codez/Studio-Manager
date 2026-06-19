package com.vcms.studio.service;

import com.vcms.studio.dto.guest.*;
import com.vcms.studio.entity.DeviceToken;
import com.vcms.studio.entity.GalleryGuest;
import com.vcms.studio.entity.GalleryGuestEventAccess;
import com.vcms.studio.entity.OtpVerification;
import com.vcms.studio.enums.ActorType;
import com.vcms.studio.repository.DeviceTokenRepository;
import com.vcms.studio.repository.EventRepository;
import com.vcms.studio.repository.GalleryGuestEventAccessRepository;
import com.vcms.studio.repository.GalleryGuestRepository;
import com.vcms.studio.security.JWTService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Map;

@Service
public class GuestAuthService {

    @Value("${cookie.secure:false}")
    private boolean cookieSecure;

    private final GalleryGuestRepository            guestRepo;
    private final GalleryGuestEventAccessRepository accessRepo;
    private final EventRepository                   eventRepo;
    private final DeviceTokenRepository             deviceTokenRepo;
    private final OtpService                        otpService;
    private final JWTService                        jwtService;

    public GuestAuthService(GalleryGuestRepository guestRepo,
                             GalleryGuestEventAccessRepository accessRepo,
                             EventRepository eventRepo,
                             DeviceTokenRepository deviceTokenRepo,
                             OtpService otpService,
                             JWTService jwtService) {
        this.guestRepo       = guestRepo;
        this.accessRepo      = accessRepo;
        this.eventRepo       = eventRepo;
        this.deviceTokenRepo = deviceTokenRepo;
        this.otpService      = otpService;
        this.jwtService      = jwtService;
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  REQUEST OTP
    // ══════════════════════════════════════════════════════════════════════════

    public ResponseEntity<?> requestOtp(GuestOtpRequest req) {
        // Confirm event exists before sending OTP
        if (!eventRepo.existsById(req.eventId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error("Event not found."));
        }
        try {
            otpService.sendGuestAccessOtp(req.phoneNumber, req.eventId);
            return ResponseEntity.ok(Map.of("message", "OTP sent."));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(error(e.getMessage()));
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  VERIFY OTP → issue tokens + grant access
    // ══════════════════════════════════════════════════════════════════════════

    @Transactional
    public ResponseEntity<?> verifyOtp(GuestVerifyOtpRequest req, HttpServletResponse response) {
        // Confirm event exists
        var event = eventRepo.findById(req.eventId).orElse(null);
        if (event == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error("Event not found."));
        }

        // Verify OTP
        OtpVerification otp;
        try {
            otp = otpService.verifyGuestAccessOtp(req.phoneNumber, req.otp, req.eventId);
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error(e.getMessage()));
        }

        // Create guest if first time, otherwise load existing
        GalleryGuest guest = guestRepo.findByPhoneNumber(req.phoneNumber).orElse(null);
        if (guest == null) {
            guest = new GalleryGuest();
            guest.setPhoneNumber(req.phoneNumber);
            guest.setPhoneVerified(true);
            // Use provided name, or fall back to phone number as placeholder
            guest.setName(req.name != null && !req.name.isBlank() ? req.name : req.phoneNumber);
            guest = guestRepo.save(guest);
        }

        // Upsert event access row
        GalleryGuestEventAccess access = accessRepo
                .findByGuestIdAndEventId(guest.getId(), req.eventId)
                .orElse(null);

        if (access == null) {
            access = new GalleryGuestEventAccess();
            access.setGuest(guest);
            access.setEvent(event);
        }
        access.setLastAccessedAt(LocalDateTime.now());
        accessRepo.save(access);

        // Consume OTP atomically with the access grant
        otpService.consume(otp);

        // Rotate device token for this guest
        deviceTokenRepo.deleteByActorIdAndActorType(guest.getId(), ActorType.GUEST);
        issueDeviceTokenCookie(response, guest.getId(), ActorType.GUEST,
                jwtService.guestDeviceTtlMs());

        String accessToken = jwtService.generateGuestAccessToken(guest.getId());
        return ResponseEntity.ok(
                new GuestLoginResponse(accessToken, guest.getId(), req.eventId));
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
        if (dt == null || dt.isExpired() || dt.getActorType() != ActorType.GUEST) {
            return ResponseEntity.status(401).body(error("Invalid or expired device token."));
        }

        GalleryGuest guest = guestRepo.findById(dt.getActorId())
                .orElseThrow(() -> new RuntimeException("Guest not found"));

        String newAccessToken = jwtService.generateGuestAccessToken(guest.getId());
        return ResponseEntity.ok(Map.of("accessToken", newAccessToken));
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  LOGOUT
    // ══════════════════════════════════════════════════════════════════════════

    public ResponseEntity<?> logout(HttpServletRequest request, HttpServletResponse response) {
        String tokenValue = extractDeviceTokenFromCookie(request);
        if (tokenValue != null) {
            deviceTokenRepo.findByToken(tokenValue).ifPresent(deviceTokenRepo::delete);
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
                String.format("guestDeviceToken=%s; Max-Age=%d; Path=/api/auth/guest; HttpOnly%s; SameSite=Strict",
                        tokenValue, ttlSeconds, secureFlag));
    }

    private void clearDeviceTokenCookie(HttpServletResponse response) {
        String secureFlag = cookieSecure ? "; Secure" : "";
        response.addHeader("Set-Cookie",
                "guestDeviceToken=; Max-Age=0; Path=/api/auth/guest; HttpOnly" + secureFlag + "; SameSite=Strict");
    }

    private String extractDeviceTokenFromCookie(HttpServletRequest request) {
        if (request.getCookies() == null) return null;
        return Arrays.stream(request.getCookies())
                .filter(c -> "guestDeviceToken".equals(c.getName()))
                .map(jakarta.servlet.http.Cookie::getValue)
                .findFirst()
                .orElse(null);
    }

    private Map<String, String> error(String msg) {
        return Map.of("error", msg);
    }
}
