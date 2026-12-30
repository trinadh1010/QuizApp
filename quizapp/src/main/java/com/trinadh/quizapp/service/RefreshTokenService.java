package com.trinadh.quizapp.service;

import com.trinadh.quizapp.dao.RefreshTokenDao;
import com.trinadh.quizapp.dao.UserDao;
import com.trinadh.quizapp.model.RefreshToken;
import com.trinadh.quizapp.model.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Refresh tokens: random 256-bit strings, stored only as SHA-256 hashes.
 * Every refresh replaces the token (rotation). Presenting an already used token revokes all tokens of that user.
 */
@Service
public class RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    /** A used-up refresh token: its user and the workspace the session was in. */
    public record Consumed(User user, Long organizationId) {
    }

    @Autowired
    private RefreshTokenDao refreshTokenDao;

    @Autowired
    private UserDao userDao;

    @Value("${jwt.refresh-expiration}")
    private long refreshExpirationMs;

    @Transactional
    public String issue(User user, Long organizationId) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshToken token = new RefreshToken();
        token.setTokenHash(hash(raw));
        token.setUserId(user.getId());
        token.setOrganizationId(organizationId);
        token.setExpiresAt(LocalDateTime.now().plusSeconds(refreshExpirationMs / 1000));
        refreshTokenDao.save(token);

        // keep the table small
        refreshTokenDao.deleteExpired(LocalDateTime.now());
        return raw;
    }

    /** Validates and uses up a refresh token, returns its user. Throws 401 when it cannot be used. */
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public Consumed consume(String raw) {
        RefreshToken token = refreshTokenDao.findByTokenHash(hash(raw))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));

        if (token.isRevoked()) {
            // A used token came back: treat it as stolen and end all sessions of this user.
            refreshTokenDao.revokeAllForUser(token.getUserId());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token");
        }
        if (token.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Your session has expired. Please log in again.");
        }

        token.setRevoked(true);
        refreshTokenDao.save(token);

        User user = userDao.findById(token.getUserId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));
        return new Consumed(user, token.getOrganizationId());
    }

    @Transactional
    public void revoke(String raw) {
        Optional<RefreshToken> token = refreshTokenDao.findByTokenHash(hash(raw));
        token.ifPresent(t -> {
            t.setRevoked(true);
            refreshTokenDao.save(t);
        });
    }

    @Transactional
    public void revokeAllForUser(Long userId) {
        refreshTokenDao.revokeAllForUser(userId);
    }

    private String hash(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
