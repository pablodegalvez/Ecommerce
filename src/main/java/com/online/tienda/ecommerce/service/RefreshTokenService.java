package com.online.tienda.ecommerce.service;


import com.online.tienda.ecommerce.entity.RefreshToken;
import com.online.tienda.ecommerce.entity.User;
import com.online.tienda.ecommerce.exception.NotFoundResourceException;
import com.online.tienda.ecommerce.exception.TokenRefreshException;
import com.online.tienda.ecommerce.repository.RefreshTokenRepository;
import com.online.tienda.ecommerce.repository.UserRepository;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Value("${jwt.refreshExpiration}")
    private long refreshExpiration;

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;

    @Transactional
    public String createRefreshToken(String email) {
        String normalizedEmail = normalizeEmail(email);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new NotFoundResourceException("User not found with email: " + normalizedEmail));

        String rawToken = generateRawToken();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(hashToken(rawToken));
        refreshToken.setTokenFamily(UUID.randomUUID());
        refreshToken.setCreatedAt(Instant.now());
        refreshToken.setExpiryDate(Instant.now().plusMillis(refreshExpiration));
        refreshToken.setRevoked(false);

        refreshTokenRepository.save(refreshToken);
        return rawToken;
    }

    @Transactional
    public RotatedRefreshToken rotateRefreshToken(String rawRefreshToken) {
        String tokenHash = hashToken(rawRefreshToken);

        RefreshToken storedToken = refreshTokenRepository.findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new TokenRefreshException("Refresh token not found"));

        if (storedToken.isRevoked()) {
            refreshTokenRepository.revokeByTokenFamily(storedToken.getTokenFamily());
            throw new TokenRefreshException("Refresh token reuse detected. Please sign in again");
        }

        if (storedToken.getExpiryDate().isBefore(Instant.now())) {
            storedToken.setRevoked(true);
            refreshTokenRepository.save(storedToken);
            throw new TokenRefreshException("Refresh token was expired. Please make a new sign in request");
        }

        String newRawToken = generateRawToken();
        String newTokenHash = hashToken(newRawToken);

        storedToken.setRevoked(true);
        storedToken.setReplacedByTokenHash(newTokenHash);

        RefreshToken newToken = new RefreshToken();
        newToken.setTokenHash(newTokenHash);
        newToken.setTokenFamily(storedToken.getTokenFamily());
        newToken.setUser(storedToken.getUser());
        newToken.setCreatedAt(Instant.now());
        newToken.setExpiryDate(storedToken.getExpiryDate());
        newToken.setRevoked(false);

        refreshTokenRepository.save(storedToken);
        refreshTokenRepository.save(newToken);

        return new RotatedRefreshToken(newRawToken, storedToken.getUser().getEmail());
    }

    @Transactional
    public void revokeRefreshToken(String rawRefreshToken) {
        String tokenHash = hashToken(rawRefreshToken);
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });
    }

    private String generateRawToken() {
        byte[] bytes = new byte[64];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashedBytes = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashedBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public int purgeExpiredRefreshTokens() {
        return refreshTokenRepository.deleteExpired(Instant.now());
    }

    public record RotatedRefreshToken(String rawRefreshToken, String userEmail) {
    }

}
