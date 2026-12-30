package com.trinadh.quizapp.security;

import com.trinadh.quizapp.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

/**
 * Creates and validates the short-lived JWT access tokens.
 * Uses the jwt.secret / jwt.expiration properties.
 */
@Service
public class JwtService {

    public enum TokenStatus { VALID, EXPIRED, INVALID }

    public record ParsedToken(TokenStatus status, String username, Long organizationId) {
    }

    private final SecretKey key;
    private final long expirationMs;

    public JwtService(@Value("${jwt.secret}") String secret,
                      @Value("${jwt.expiration}") long expirationMs) {
        this.key = buildKey(secret);
        this.expirationMs = expirationMs;
    }

    /**
     * The secret may be a Base64 string (what "openssl rand -base64 48" prints) or any plain text.
     * Either way it must be at least 32 bytes long, otherwise startup stops with a clear message.
     */
    private static SecretKey buildKey(String secret) {
        if (secret == null || secret.isBlank() || secret.startsWith("change_me")) {
            throw new IllegalStateException("JWT_SECRET is missing or still the example value. "
                    + "Put a long random value in quizapp/.env, for example the output of: openssl rand -base64 48");
        }
        byte[] bytes;
        try {
            bytes = Decoders.BASE64.decode(secret.trim());
        } catch (RuntimeException notBase64) {
            bytes = secret.trim().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        }
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET is too short: it needs at least 32 bytes "
                    + "(about 44 Base64 characters). Generate one with: openssl rand -base64 48");
        }
        return Keys.hmacShaKeyFor(bytes);
    }

    /** organizationId = the workspace (organization or group) the user is working in, or null. */
    public String generateAccessToken(User user, Long organizationId) {
        Date now = new Date();
        return Jwts.builder()
                .subject(user.getUsername())
                .claim("uid", user.getId())
                .claim("role", user.getRole().name())
                .claim("org", organizationId)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expirationMs))
                .signWith(key)
                .compact();
    }

    /** Checks signature and expiry. Never throws. */
    public ParsedToken parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            String subject = claims.getSubject();
            if (subject == null) {
                return new ParsedToken(TokenStatus.INVALID, null, null);
            }
            Number org = claims.get("org", Number.class);
            return new ParsedToken(TokenStatus.VALID, subject, org == null ? null : org.longValue());
        } catch (ExpiredJwtException e) {
            return new ParsedToken(TokenStatus.EXPIRED, null, null);
        } catch (JwtException | IllegalArgumentException e) {
            return new ParsedToken(TokenStatus.INVALID, null, null);
        }
    }

    public long getExpirationSeconds() {
        return expirationMs / 1000;
    }
}
