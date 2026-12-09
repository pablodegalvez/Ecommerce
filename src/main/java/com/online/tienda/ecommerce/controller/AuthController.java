package com.online.tienda.ecommerce.controller;


import com.online.tienda.ecommerce.dto.*;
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

        // Generamos el RefreshToken de larga duración guardándolo en PostgreSQL
        String refreshToken = refreshTokenService.createRefreshToken(userDetails.getEmail());

        return ResponseEntity.ok(new AuthResponse(jwt, refreshToken, "Bearer", userDetails.getEmail(), userDetails.getUsername(), roles));
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(@Valid @RequestBody RegisterRequest registerRequest) {

        userService.registerUser(registerRequest);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("message", "User registered successfully"));
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenRefreshResponse> refresh(@Valid @RequestBody TokenRefreshRequest request) {
        RefreshTokenService.RotatedRefreshToken rotatedRefreshToken = refreshTokenService.rotateRefreshToken(request.refreshToken());
        String accessToken = jwtProvider.generateTokenFromEmail(rotatedRefreshToken.userEmail());

        return ResponseEntity.ok(new TokenRefreshResponse(accessToken, rotatedRefreshToken.rawRefreshToken(), "Bearer"));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(@Valid @RequestBody LogoutRequest request) {
        refreshTokenService.revokeRefreshToken(request.refreshToken());
        return ResponseEntity.ok(Map.of("message", "Log out successful. Refresh token revoked."));
    }

}
