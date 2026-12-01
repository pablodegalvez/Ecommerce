package com.online.tienda.ecommerce.dto;

import java.util.List;

public record AuthResponse(
        String token,
        String refreshToken,
        String type,
        String email,
        String username,
        List<String> roles
) {
    public AuthResponse(String token, String refreshToken, String email, String username, List<String> roles) {
        this(token, refreshToken, "Bearer", email, username, roles);
    }
}
