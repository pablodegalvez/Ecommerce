package com.online.tienda.ecommerce.security;



import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.time.Instant;

@Component
@Slf4j
public class JwtProvider {

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${jwt.expiration}")
    private long expiration;

    private SecretKey secretKey;

    @PostConstruct
    public void init() {
        this.secretKey = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
    }

    //Para generar el token
    public String generateJwtToken(Authentication authentication) {

        if (authentication == null || authentication.getPrincipal() == null) {
            throw new IllegalArgumentException("Authentication object is null");
        }

        if (!(authentication.getPrincipal() instanceof UserAdapter)) {
            throw new IllegalArgumentException("The authentication principal must be an instance of UserAdapter");
        }

        UserAdapter userAdapter = (UserAdapter) authentication.getPrincipal();

        Instant now = Instant.now();
        Instant expirationTime =now.plusMillis(expiration);

        return Jwts.builder()
                .subject(userAdapter.getEmail())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expirationTime))
                .signWith(secretKey)
                .compact();

    }

    //Para obtener el email del token que haría de subject
    public String getEmailFromJwtToken(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    // Este método es un "atajo" para cuando NO hay un login con contraseña en marcha
    public String generateTokenFromEmail(String email) {
        Instant now = Instant.now();
        Instant expirationTime = now.plusMillis(expiration); // Usa los 15 minutos

        return Jwts.builder()
                .subject(email)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expirationTime))
                .signWith(secretKey)
                .compact();
    }

    public boolean validateJwtToken(String token) {
        try {
            Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token);
            return true;
        }  catch (JwtException | IllegalArgumentException e) {
            log.warn("Invalid JWT token: {}", e.getMessage());
            return false;
        }
    }

}
