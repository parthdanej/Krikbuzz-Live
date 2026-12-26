package com.krikbuzz.live.dto;

import com.krikbuzz.live.entity.Role;

public record AuthResponse(
        String token,
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        UserInfo user) {

    public record UserInfo(String id, String email, String username, String name, Role role) {
    }
}
