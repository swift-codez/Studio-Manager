package com.vcms.studio.repository;

import com.vcms.studio.entity.OtpVerification;
import com.vcms.studio.enums.OtpType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface OtpVerificationRepository extends JpaRepository<OtpVerification, UUID> {

    // Most recent active (not expired, not consumed) OTP for a phone + type
    @Query("""
            SELECT o FROM OtpVerification o
            WHERE o.phoneNumber = :phone
              AND o.type = :type
              AND o.consumedAt IS NULL
              AND o.expiresAt > :now
            ORDER BY o.createdAt DESC
            LIMIT 1
            """)
    Optional<OtpVerification> findLatestActive(
            @Param("phone") String phoneNumber,
            @Param("type") OtpType type,
            @Param("now") LocalDateTime now);

    // Most recent active OTP scoped to a specific event (for GUEST_ACCESS)
    @Query("""
            SELECT o FROM OtpVerification o
            WHERE o.phoneNumber = :phone
              AND o.type = 'GUEST_ACCESS'
              AND o.eventId = :eventId
              AND o.consumedAt IS NULL
              AND o.expiresAt > :now
            ORDER BY o.createdAt DESC
            LIMIT 1
            """)
    Optional<OtpVerification> findLatestActiveForEvent(
            @Param("phone") String phoneNumber,
            @Param("eventId") UUID eventId,
            @Param("now") LocalDateTime now);

    // Count OTP requests for a phone in the last hour (rate-limit cap)
    @Query("""
            SELECT COUNT(o) FROM OtpVerification o
            WHERE o.phoneNumber = :phone
              AND o.type = :type
              AND o.createdAt > :since
            """)
    long countRequestsSince(
            @Param("phone") String phoneNumber,
            @Param("type") OtpType type,
            @Param("since") LocalDateTime since);

    // Most recent OTP for resend-cooldown check (any state)
    @Query("""
            SELECT o FROM OtpVerification o
            WHERE o.phoneNumber = :phone
              AND o.type = :type
            ORDER BY o.createdAt DESC
            LIMIT 1
            """)
    Optional<OtpVerification> findMostRecent(
            @Param("phone") String phoneNumber,
            @Param("type") OtpType type);

    // Most recent OTP that has been verified but not yet consumed (used in step 3 of signup)
    @Query("""
            SELECT o FROM OtpVerification o
            WHERE o.phoneNumber = :phone
              AND o.type = :type
              AND o.verifiedAt IS NOT NULL
              AND o.consumedAt IS NULL
            ORDER BY o.verifiedAt DESC
            LIMIT 1
            """)
    Optional<OtpVerification> findLatestVerifiedUnconsumed(
            @Param("phone") String phoneNumber,
            @Param("type") OtpType type);

    /**
     * Atomically increments attemptCount in a REQUIRES_NEW transaction so it always
     * commits regardless of whether the caller's transaction rolls back.
     * This prevents attempt count from being lost when the wrong OTP is submitted.
     */
    @Modifying
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @Query("UPDATE OtpVerification o SET o.attemptCount = o.attemptCount + 1 WHERE o.id = :id")
    void incrementAttemptCount(@Param("id") UUID id);
}
