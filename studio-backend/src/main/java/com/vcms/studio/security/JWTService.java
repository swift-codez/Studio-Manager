package com.vcms.studio.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

@Service
public class JWTService {

    @Value("${jwt.secret}")
    private String secret;

    // Access token — 15 minutes for production
    private static final long ACCESS_TOKEN_EXPIRY = 1000L * 60 * 1;

    // Refresh token — 7 days
    private static final long REFRESH_TOKEN_EXPIRY = 1000L * 60 * 60 * 24 * 7;

    public String generateToken(String email) {
        Map<String, Object> claims = new HashMap<>();
        System.out.println("NEW ACCESS TOKEN GENERATED");
        return Jwts.builder()
                .claims()
                .add(claims)
                .subject(email)
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + ACCESS_TOKEN_EXPIRY))
                .and()
                .signWith(getKey())
                .compact();
    }

    public String generateRefreshToken(String email) {
        Map<String, Object> claims = new HashMap<>();
        return Jwts.builder()
                .claims()
                .add(claims)
                .subject(email)
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + REFRESH_TOKEN_EXPIRY))
                .and()
                .signWith(getKey())
                .compact();
    }

    private SecretKey getKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secret);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    public <T> T extractClaim(String token, Function<Claims, T> resolver) {
        final Claims claims = extractAllClaims(token);
        return resolver.apply(claims);
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean validateToken(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return username.equals(userDetails.getUsername()) && !isTokenExpired(token);
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    /**
     * Returns true if token is expired, without throwing.
     * Use this in the filter to distinguish expired vs invalid.
     */
    public boolean isTokenExpiredSilently(String token) {
        try {
            return isTokenExpired(token);
        } catch (ExpiredJwtException e) {
            return true;
        }
    }

    /**
     * Extract username even from an expired token (needed in filter to identify the user).
     * Returns null if the token is completely invalid (bad signature, malformed).
     */
    public String extractUsernameIgnoreExpiry(String token) {
        try {
            return extractUsername(token);
        } catch (ExpiredJwtException e) {
            // Token is expired but structurally valid — get subject from exception claims
            return e.getClaims().getSubject();
        } catch (Exception e) {
            return null; // truly invalid token
        }
    }
}