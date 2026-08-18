package com.aza.stationmanagement.dto.auth;

public record LoginResponseDTO(
        String accessToken,
        String tokenType,
        long expiresIn,
        boolean mustChangePassword
) {
}
