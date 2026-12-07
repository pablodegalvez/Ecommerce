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

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    @Value("${jwt.refreshExpiration}")
    private long refreshExpiration;

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;

    // Crear o renovar el Refresh Token (Se usará durante el Login)
    @Transactional
    public RefreshToken createRefreshToken(String email) {
        String normalizedEmail = normalizeEmail(email);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new NotFoundResourceException("User not found with email: " + normalizedEmail));

        // Por seguridad, si el usuario ya tenía un token de refresco viejo en la BD, lo borramos
        refreshTokenRepository.deleteByUser(user);

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        // Calculamos la fecha de caducidad (7 días en el futuro)
        refreshToken.setExpiryDate(Instant.now().plusMillis(refreshExpiration));
        // Generamos una cadena aleatoria única y segura de 36 caracteres (ej: 123e4567-e89b-12d3-a456-426614174000)
        refreshToken.setToken(UUID.randomUUID().toString());

        return refreshTokenRepository.save(refreshToken);
    }

    // Verificar si el token ha caducado
    public RefreshToken verifyExpiration(RefreshToken token) {
        if (token.getExpiryDate().isBefore(Instant.now())) {
            refreshTokenRepository.delete(token);
            throw new TokenRefreshException(token.getToken(), "Refresh token was expired. Please make a new signin request");
        }
        return token;
    }

    // Buscar el token en la base de datos
    public Optional<RefreshToken> findByToken(String token) {
        return refreshTokenRepository.findByToken(token);
    }

    // Borrar el token por usuario (Logout)
    @Transactional
    public void deleteByUserEmail(String email) {
        String normalizedEmail = normalizeEmail(email);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new NotFoundResourceException("User not found with email: " + normalizedEmail));
        refreshTokenRepository.deleteByUser(user);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }





}
