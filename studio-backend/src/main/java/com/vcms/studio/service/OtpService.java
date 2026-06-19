package com.vcms.studio.service;

import com.vcms.studio.entity.OtpVerification;
import com.vcms.studio.enums.OtpType;
import com.vcms.studio.repository.OtpVerificationRepository;
import com.vcms.studio.sms.SmsSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class OtpService {

    // ── Constants ──────────────────────────────────────────────────────────────
    private static final int    OTP_LENGTH         = 6;
    private static final int    OTP_TTL_MINUTES    = 5;
    private static final int    MAX_ATTEMPTS       = 5;
    private static final int    RESEND_COOLDOWN_S  = 60;   // seconds between resend requests
    private static final int    HOURLY_CAP         = 5;    // max OTP requests per phone per hour

    private final OtpVerificationRepository otpRepo;
    private final PasswordEncoder           encoder;
    private final SmsSender                 smsSender;
    private final SecureRandom              random = new SecureRandom();

    public OtpService(OtpVerificationRepository otpRepo,
                      PasswordEncoder encoder,
                      SmsSender smsSender) {
        this.otpRepo   = otpRepo;
        this.encoder   = encoder;
        this.smsSender = smsSender;
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  GENERATE & SEND
    // ══════════════════════════════════════════════════════════════════════════

    /**
     * Generates a new OTP for {@code PHOTOGRAPHER_SIGNUP}.
     * Enforces resend cooldown and hourly cap before creating the record.
     */
    @Transactional
    public void sendPhotographerSignupOtp(String phoneNumber) {
        enforceRateLimits(phoneNumber, OtpType.PHOTOGRAPHER_SIGNUP);
        String rawOtp = generateRawOtp();
        saveOtp(phoneNumber, rawOtp, OtpType.PHOTOGRAPHER_SIGNUP, null);
        smsSender.send(phoneNumber, "Your studio signup code: " + rawOtp + ". Valid for 5 minutes.");
    }

    /**
     * Generates a new OTP for {@code GUEST_ACCESS} tied to a specific event.
     * Enforces resend cooldown and hourly cap before creating the record.
     */
    @Transactional
    public void sendGuestAccessOtp(String phoneNumber, UUID eventId) {
        enforceRateLimits(phoneNumber, OtpType.GUEST_ACCESS);
        String rawOtp = generateRawOtp();
        saveOtp(phoneNumber, rawOtp, OtpType.GUEST_ACCESS, eventId);
        smsSender.send(phoneNumber, "Your gallery access code: " + rawOtp + ". Valid for 5 minutes.");
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  VERIFY
    // ══════════════════════════════════════════════════════════════════════════

    /**
     * Validates the OTP for PHOTOGRAPHER_SIGNUP.
     * Increments attemptCount on every call. Sets verifiedAt on success.
     *
     * Not annotated @Transactional — each individual repo call uses its own transaction
     * (or participates in the caller's if one exists). This prevents Spring from marking
     * an outer caller transaction as rollback-only when an IllegalStateException is thrown.
     *
     * @return the verified OtpVerification (caller must consume it later)
     * @throws IllegalStateException if OTP is expired / locked / already consumed / wrong
     */
    public OtpVerification verifyPhotographerSignupOtp(String phoneNumber, String rawOtp) {
        OtpVerification otp = loadActiveOtp(phoneNumber, OtpType.PHOTOGRAPHER_SIGNUP, null);
        return doVerify(otp, rawOtp);
    }

    /**
     * Validates the OTP for GUEST_ACCESS scoped to a specific event.
     * Not annotated @Transactional — see verifyPhotographerSignupOtp for rationale.
     */
    public OtpVerification verifyGuestAccessOtp(String phoneNumber, String rawOtp, UUID eventId) {
        OtpVerification otp = loadActiveOtp(phoneNumber, OtpType.GUEST_ACCESS, eventId);
        return doVerify(otp, rawOtp);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  CONSUME  (call atomically with the terminal action)
    // ══════════════════════════════════════════════════════════════════════════

    /**
     * Marks the OTP as consumed. Must be called in the same transaction as the
     * action it gates (account creation / access grant) to prevent replay attacks.
     */
    @Transactional
    public void consume(OtpVerification otp) {
        if (otp.isConsumed()) {
            throw new IllegalStateException("OTP has already been consumed.");
        }
        otp.setConsumedAt(LocalDateTime.now());
        otpRepo.save(otp);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  PRIVATE HELPERS
    // ══════════════════════════════════════════════════════════════════════════

    private String generateRawOtp() {
        int bound = (int) Math.pow(10, OTP_LENGTH);
        return String.format("%0" + OTP_LENGTH + "d", random.nextInt(bound));
    }

    private void saveOtp(String phoneNumber, String rawOtp, OtpType type, UUID eventId) {
        OtpVerification otp = new OtpVerification();
        otp.setPhoneNumber(phoneNumber);
        otp.setOtpHash(encoder.encode(rawOtp));
        otp.setType(type);
        otp.setEventId(eventId);
        otp.setExpiresAt(LocalDateTime.now().plusMinutes(OTP_TTL_MINUTES));
        otpRepo.save(otp);
    }

    private OtpVerification loadActiveOtp(String phoneNumber, OtpType type, UUID eventId) {
        Optional<OtpVerification> opt;
        if (type == OtpType.GUEST_ACCESS && eventId != null) {
            opt = otpRepo.findLatestActiveForEvent(phoneNumber, eventId, LocalDateTime.now());
        } else {
            opt = otpRepo.findLatestActive(phoneNumber, type, LocalDateTime.now());
        }
        return opt.orElseThrow(() ->
                new IllegalStateException("No active OTP found. Please request a new one."));
    }

    private OtpVerification doVerify(OtpVerification otp, String rawOtp) {
        if (otp.isLocked()) {
            throw new IllegalStateException(
                    "Too many wrong attempts. Please request a new OTP.");
        }
        if (otp.isExpired()) {
            throw new IllegalStateException("OTP has expired. Please request a new one.");
        }
        if (otp.isConsumed()) {
            throw new IllegalStateException("OTP has already been used.");
        }

        // Atomically increment attempt count in a REQUIRES_NEW transaction — this commit
        // is independent of any caller transaction, so the count persists even if we
        // subsequently throw (wrong OTP) and even if the caller's transaction rolls back.
        otpRepo.incrementAttemptCount(otp.getId());
        int newAttemptCount = otp.getAttemptCount() + 1;
        otp.setAttemptCount(newAttemptCount); // keep in-memory state consistent

        if (!encoder.matches(rawOtp, otp.getOtpHash())) {
            int remaining = MAX_ATTEMPTS - newAttemptCount;
            if (remaining <= 0) {
                throw new IllegalStateException(
                        "Too many wrong attempts. Please request a new OTP.");
            }
            throw new IllegalStateException(
                    "Incorrect OTP. " + remaining + " attempt(s) remaining.");
        }

        // Correct OTP — persist verifiedAt. This save participates in the caller's
        // transaction (if one exists) or creates its own micro-transaction.
        otp.setVerifiedAt(LocalDateTime.now());
        return otpRepo.save(otp);
    }

    private void enforceRateLimits(String phoneNumber, OtpType type) {
        // 1. Resend cooldown — 60 seconds between requests
        Optional<OtpVerification> last = otpRepo.findMostRecent(phoneNumber, type);
        if (last.isPresent()) {
            LocalDateTime cooldownEnd = last.get().getCreatedAt().plusSeconds(RESEND_COOLDOWN_S);
            if (LocalDateTime.now().isBefore(cooldownEnd)) {
                long secondsLeft = java.time.Duration
                        .between(LocalDateTime.now(), cooldownEnd).getSeconds();
                throw new IllegalStateException(
                        "Please wait " + secondsLeft + " second(s) before requesting a new OTP.");
            }
        }

        // 2. Hourly cap — max 5 requests per phone per hour
        long countLastHour = otpRepo.countRequestsSince(
                phoneNumber, type, LocalDateTime.now().minusHours(1));
        if (countLastHour >= HOURLY_CAP) {
            throw new IllegalStateException(
                    "Too many OTP requests. Please try again later.");
        }
    }
}
