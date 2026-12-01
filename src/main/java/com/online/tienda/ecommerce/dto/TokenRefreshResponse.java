package com.online.tienda.ecommerce.dto;



public record TokenRefreshResponse(
        String accessToken,
        String refreshToken,
        String tokenType // "Bearer"
) {
}
