package com.vcms.studio.security;

import com.vcms.studio.enums.ActorType;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

@Service
public class JWTService {

    @Value("${jwt.secret}")
    private String secret;

    // Access token TTLs
    private static final long PHOTOGRAPHER_ACCESS_TTL = 1000L * 60 * 15;      // 15 minutes
    private static final long GUEST_ACCESS_TTL        = 1000L * 60 * 60;      // 60 minutes

    // Device/refresh token TTLs
    private static final long PHOTOGRAPHER_DEVICE_TTL = 1000L * 60 * 60 * 24 * 7;   // 7 days
    private static final long GUEST_DEVICE_TTL        = 1000L * 60 * 60 * 24 * 90;  // 90 days

    // Claim key constants
    private static final String CLAIM_ROLE     = "role";
    private static final String CLAIM_USERNAME = "username";

    // ══════════════════════════════════════════════════════════════════════════
    //  GENERATE
    // ══════════════════════════════════════════════════════════════════════════

    /**
     * Issues an access token for a photographer.
     * sub = photographerId (UUID string), role = PHOTOGRAPHER, username = username
     */
    public String generatePhotographerAccessToken(UUID photographerId, String username) {
        return buildToken(
                photographerId.toString(),
                Map.of(CLAIM_ROLE, ActorType.PHOTOGRAPHER.name(),
                       CLAIM_USERNAME, username),
                PHOTOGRAPHER_ACCESS_TTL
        );
    }

    /**
     * Issues an access token for a gallery guest.
     * sub = guestId (UUID string), role = GUEST
     */
    public String generateGuestAccessToken(UUID guestId) {
        return buildToken(
                guestId.toString(),
                Map.of(CLAIM_ROLE, ActorType.GUEST.name()),
                GUEST_ACCESS_TTL
        );
    }

    /**
     * Issues a short-lived signup token after OTP verification (step 2 of photographer signup).
     * sub = phoneNumber, role = PHOTOGRAPHER_SIGNUP_PENDING (not a real role — guards step 3 only)
     */
    public String generateSignupToken(String phoneNumber) {
        return buildToken(
                phoneNumber,
                Map.of(CLAIM_ROLE, "PHOTOGRAPHER_SIGNUP_PENDING"),
                1000L * 60 * 10   // 10 minutes
        );
    }

    /**
     * Generates an opaque device/refresh token string (UUID — not a JWT).
     * Stored in DB, delivered as httpOnly cookie.
     */
    public String generateDeviceTokenValue() {
        return UUID.randomUUID().toString();
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  EXTRACT
    // ══════════════════════════════════════════════════════════════════════════

    /** Returns the subject (actorId or phoneNumber for signup tokens). */
    public String extractActorId(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    /** Returns the role claim string (e.g. "PHOTOGRAPHER", "GUEST"). */
    public String extractRole(String token) {
        return extractClaim(token, claims -> claims.get(CLAIM_ROLE, String.class));
    }

    /** Returns the username claim (only present on photographer tokens). */
    public String extractUsername(String token) {
        return extractClaim(token, claims -> claims.get(CLAIM_USERNAME, String.class));
    }

    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    public <T> T extractClaim(String token, Function<Claims, T> resolver) {
        return resolver.apply(extractAllClaims(token));
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  VALIDATE
    // ══════════════════════════════════════════════════════════════════════════

    public boolean isTokenExpired(String token) {
        try {
            return extractExpiration(token).before(new Date());
        } catch (ExpiredJwtException e) {
            return true;
        }
    }

    /**
     * Extracts the actorId even from an expired token.
     * Returns null if the token is completely invalid (bad signature / malformed).
     */
    public String extractActorIdIgnoreExpiry(String token) {
        try {
            return extractActorId(token);
        } catch (ExpiredJwtException e) {
            return e.getClaims().getSubject();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Extracts the role even from an expired token.
     * Returns null if the token is completely invalid.
     */
    public String extractRoleIgnoreExpiry(String token) {
        try {
            return extractRole(token);
        } catch (ExpiredJwtException e) {
            return e.getClaims().get(CLAIM_ROLE, String.class);
        } catch (Exception e) {
            return null;
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  TTL HELPERS  (used by auth services to set DeviceToken.expiresAt)
    // ══════════════════════════════════════════════════════════════════════════

    public long photographerDeviceTtlMs() { return PHOTOGRAPHER_DEVICE_TTL; }
    public long guestDeviceTtlMs()        { return GUEST_DEVICE_TTL; }

    // ══════════════════════════════════════════════════════════════════════════
    //  PRIVATE
    // ══════════════════════════════════════════════════════════════════════════

    private String buildToken(String subject, Map<String, Object> extraClaims, long ttlMs) {
        return Jwts.builder()
                .claims()
                .add(extraClaims)
                .subject(subject)
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + ttlMs))
                .and()
                .signWith(getKey())
                .compact();
    }

    private SecretKey getKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secret);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
