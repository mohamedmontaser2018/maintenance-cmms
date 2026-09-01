package com.cmms.dto.auth;

import java.util.Set;

public record LoginResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        String username,
        Long userId,
        Set<String> permissions
) {
    public static LoginResponse of(String accessToken, String refreshToken, String username, Long userId, Set<String> permissions) {
        return new LoginResponse(accessToken, refreshToken, "Bearer", username, userId, permissions);
    }
}
