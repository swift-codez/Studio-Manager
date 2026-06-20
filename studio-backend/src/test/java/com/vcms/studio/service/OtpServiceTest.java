package com.vcms.studio.service;

import com.vcms.studio.entity.OtpVerification;
import com.vcms.studio.enums.OtpType;
import com.vcms.studio.repository.OtpVerificationRepository;
import com.vcms.studio.sms.SmsSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OtpServiceTest {

    @Mock OtpVerificationRepository otpRepo;
    @Mock SmsSender smsSender;

    // Real encoder — we need actual bcrypt matching to test verify logic
    PasswordEncoder encoder = new BCryptPasswordEncoder();

    OtpService otpService;

    @BeforeEach
    void setUp() {
        otpService = new OtpService(otpRepo, encoder, smsSender);
    }

    // ─── SEND ────────────────────────────────────────────────────────────────

    @Test
    void sendOtp_noHistory_savesHashedOtpAndSendsSms() {
        /*
         * WHY: Verifies that the raw OTP is never stored — only a bcrypt hash.
         * If someone gains read access to the DB, they cannot reverse the OTP.
         * Also confirms SmsSender is actually called (not silently skipped).
         */
        when(otpRepo.findMostRecent(any(), any())).thenReturn(Optional.empty());
        when(otpRepo.countRequestsSince(any(), any(), any())).thenReturn(0L);
        when(otpRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        otpService.sendPhotographerSignupOtp("+911234567890");

        ArgumentCaptor<OtpVerification> saved = ArgumentCaptor.forClass(OtpVerification.class);
        verify(otpRepo).save(saved.capture());
        verify(smsSender).send(eq("+911234567890"), anyString());

        String hash = saved.getValue().getOtpHash();
        assertThat(hash).isNotNull();
        assertThat(hash).doesNotMatch("\\d{6}"); // must NOT be plaintext
        assertThat(hash).startsWith("$2");        // bcrypt prefix
    }

    @Test
    void sendOtp_withinCooldown_throwsWithSecondsRemaining() {
        /*
         * WHY: The 60-second resend cooldown prevents SMS flooding / abuse.
         * We verify the error message includes how many seconds are left —
         * that's what the frontend displays to the user.
         */
        OtpVerification recent = new OtpVerification();
        recent.setCreatedAt(LocalDateTime.now().minusSeconds(30)); // 30s ago → still in cooldown

        when(otpRepo.findMostRecent(any(), any())).thenReturn(Optional.of(recent));

        assertThatThrownBy(() -> otpService.sendPhotographerSignupOtp("+911234567890"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("second(s) before requesting");

        verify(otpRepo, never()).save(any());
        verify(smsSender, never()).send(any(), any());
    }

    @Test
    void sendOtp_hourlyCapReached_throws() {
        /*
         * WHY: Without the hourly cap, an attacker could send thousands of OTPs
         * to a victim's phone number. This test ensures the cap is enforced
         * even when the cooldown has passed.
         */
        when(otpRepo.findMostRecent(any(), any())).thenReturn(Optional.empty());
        when(otpRepo.countRequestsSince(any(), any(), any())).thenReturn(5L); // at the cap

        assertThatThrownBy(() -> otpService.sendPhotographerSignupOtp("+911234567890"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Too many OTP requests");

        verify(smsSender, never()).send(any(), any());
    }

    // ─── VERIFY — HAPPY PATH ─────────────────────────────────────────────────

    @Test
    void verifyOtp_correctCode_returnsVerifiedOtp() {
        /*
         * WHY: The basic happy path — correct OTP should succeed and set verifiedAt.
         * verifiedAt is checked in the signup completion step to prevent
         * someone skipping the OTP step entirely.
         */
        String rawOtp = "123456";
        OtpVerification otp = activeOtp(rawOtp, 0);

        when(otpRepo.findLatestActive(any(), any(), any())).thenReturn(Optional.of(otp));
        when(otpRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        OtpVerification result = otpService.verifyPhotographerSignupOtp("+911234567890", rawOtp);

        assertThat(result.getVerifiedAt()).isNotNull();
    }

    // ─── VERIFY — WRONG OTP ──────────────────────────────────────────────────

    @Test
    void verifyOtp_wrongCode_throwsWithRemainingAttempts() {
        /*
         * WHY: The error message tells the user how many attempts they have left.
         * This is a UX contract — the frontend displays this number.
         * We verify the count is correct (5 max - 1 used = 4 remaining).
         */
        OtpVerification otp = activeOtp("999999", 0);

        when(otpRepo.findLatestActive(any(), any(), any())).thenReturn(Optional.of(otp));

        assertThatThrownBy(() -> otpService.verifyPhotographerSignupOtp("+911234567890", "000000"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("4 attempt(s) remaining");
    }

    @Test
    void verifyOtp_wrongCodeFifthTime_throwsLockoutMessage() {
        /*
         * WHY: On the 5th wrong attempt the message changes from "X remaining"
         * to the lockout message. Without this test, a refactor could accidentally
         * keep showing "0 remaining" instead of triggering lockout.
         */
        OtpVerification otp = activeOtp("999999", 4); // already 4 attempts used

        when(otpRepo.findLatestActive(any(), any(), any())).thenReturn(Optional.of(otp));

        assertThatThrownBy(() -> otpService.verifyPhotographerSignupOtp("+911234567890", "000000"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Too many wrong attempts");
    }

    // ─── VERIFY — GUARD CLAUSES ──────────────────────────────────────────────

    @Test
    void verifyOtp_alreadyLocked_throwsImmediately() {
        /*
         * WHY: isLocked() is checked BEFORE the hash comparison.
         * This prevents a locked account from burning CPU on bcrypt.
         * Also prevents an attacker from getting any signal from a locked OTP.
         */
        OtpVerification otp = activeOtp("123456", 5); // locked

        when(otpRepo.findLatestActive(any(), any(), any())).thenReturn(Optional.of(otp));

        assertThatThrownBy(() -> otpService.verifyPhotographerSignupOtp("+911234567890", "123456"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Too many wrong attempts");

        // incrementAttemptCount must NOT be called on a locked OTP
        verify(otpRepo, never()).incrementAttemptCount(any());
    }

    @Test
    void verifyOtp_expired_throws() {
        /*
         * WHY: OTPs expire after 5 minutes. Without this check, an OTP captured
         * from an SMS could be replayed hours later.
         */
        OtpVerification otp = new OtpVerification();
        otp.setId(UUID.randomUUID());
        otp.setOtpHash(encoder.encode("123456"));
        otp.setExpiresAt(LocalDateTime.now().minusMinutes(1)); // already expired
        otp.setAttemptCount(0);

        when(otpRepo.findLatestActive(any(), any(), any())).thenReturn(Optional.of(otp));

        assertThatThrownBy(() -> otpService.verifyPhotographerSignupOtp("+911234567890", "123456"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("expired");
    }

    @Test
    void verifyOtp_alreadyConsumed_throws() {
        /*
         * WHY: consume() is called atomically with account creation.
         * If the same OTP could be verified twice, an attacker could create
         * two accounts with one OTP. This is the replay-attack prevention test.
         */
        OtpVerification otp = activeOtp("123456", 0);
        otp.setConsumedAt(LocalDateTime.now()); // already consumed

        when(otpRepo.findLatestActive(any(), any(), any())).thenReturn(Optional.of(otp));

        assertThatThrownBy(() -> otpService.verifyPhotographerSignupOtp("+911234567890", "123456"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already been used");
    }

    @Test
    void verifyOtp_noActiveOtp_throws() {
        /*
         * WHY: If someone calls the verify endpoint without first requesting an OTP
         * (or after it expired and was cleaned up), they should get a clear error.
         */
        when(otpRepo.findLatestActive(any(), any(), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> otpService.verifyPhotographerSignupOtp("+911234567890", "123456"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No active OTP found");
    }

    // ─── CONSUME ─────────────────────────────────────────────────────────────

    @Test
    void consume_alreadyConsumed_throws() {
        /*
         * WHY: consume() is the replay-attack gate. Calling it twice on the same OTP
         * must be rejected — this prevents race conditions where two requests
         * try to complete signup with the same verified OTP simultaneously.
         */
        OtpVerification otp = activeOtp("123456", 0);
        otp.setConsumedAt(LocalDateTime.now());

        assertThatThrownBy(() -> otpService.consume(otp))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already been consumed");

        verify(otpRepo, never()).save(any());
    }

    // ─── HELPER ──────────────────────────────────────────────────────────────

    private OtpVerification activeOtp(String rawOtp, int attempts) {
        OtpVerification otp = new OtpVerification();
        otp.setId(UUID.randomUUID());
        otp.setOtpHash(encoder.encode(rawOtp));
        otp.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        otp.setAttemptCount(attempts);
        otp.setCreatedAt(LocalDateTime.now());
        return otp;
    }
}
