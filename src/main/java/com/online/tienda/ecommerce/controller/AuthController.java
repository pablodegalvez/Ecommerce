package com.online.tienda.ecommerce.controller;


import com.online.tienda.ecommerce.dto.*;
import com.online.tienda.ecommerce.entity.RefreshToken;
import com.online.tienda.ecommerce.exception.TokenRefreshException;
import com.online.tienda.ecommerce.security.JwtProvider;
import com.online.tienda.ecommerce.security.UserAdapter;
import com.online.tienda.ecommerce.service.RefreshTokenService;
import com.online.tienda.ecommerce.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;


@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@CrossOrigin
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtProvider jwtProvider;

    private final UserService userService;

    private final RefreshTokenService refreshTokenService;

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest loginRequest) {

        //authenticationManager es capaz de encontrar el UserDetailsService y el Bean BCryptPasswordEncoder y usarlos a través de un AuthenticationProvider.
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRequest.email(), loginRequest.password())
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        String jwt = jwtProvider.generateJwtToken(authentication);

        UserAdapter userDetails = (UserAdapter) authentication.getPrincipal();
        List<String> roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        // Generamos el RefreshToken de larga duración (7 días) guardándolo en PostgreSQL
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(userDetails.getEmail());

        return ResponseEntity.ok(new AuthResponse(jwt, refreshToken.getToken(), "Bearer", userDetails.getEmail(), userDetails.getUsername(), roles));
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(@Valid @RequestBody RegisterRequest registerRequest) {

        userService.registerUser(registerRequest);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("message", "User registered successfully"));
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenRefreshResponse> refresh(@Valid @RequestBody TokenRefreshRequest request) {

        String requestRefreshToken = request.refreshToken();

        return refreshTokenService.findByToken(requestRefreshToken) // 1. Buscar el RefreshToken en la BD
                .map(refreshTokenService::verifyExpiration)         // 2. Comprobar que no haya caducado o lanza excepción
                .map(RefreshToken::getUser)                         // 3. Obtener el usuario asociado
                .map(user -> {
                    // 4. Firmar un NUEVO Access Token corto usando el email del usuario ("el atajo")
                    String token = jwtProvider.generateTokenFromEmail(user.getEmail());

                    // Respondemos al cliente con el nuevo par listo
                    return ResponseEntity.ok(new TokenRefreshResponse(token, requestRefreshToken, "Bearer"));
                })
                // Si el token no se encuentra en PostgreSQL, lanzamos nuestra excepción de seguridad
                .orElseThrow(() -> new TokenRefreshException(requestRefreshToken, "Refresh token is not in database!"));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(@Valid @RequestBody LogoutRequest request) {

        String requestRefreshToken = request.refreshToken();

        refreshTokenService.findByToken(requestRefreshToken)
                .map(RefreshToken::getUser)
                .ifPresent(user -> {
                    refreshTokenService.deleteByUserEmail(user.getEmail());
                });

        // Siempre devolvemos un mensaje de éxito por seguridad, exista o no el token
        return ResponseEntity.ok(Map.of("message", "Log out successful. Refresh token revoked."));
    }

}
