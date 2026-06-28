package org.com.paycore.auth.dto;

public record AuthResponse(
        Long userId,
        String email,
        String token,
        long expiresInMs
) {}
