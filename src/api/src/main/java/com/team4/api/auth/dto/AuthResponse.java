package com.team4.api.auth.dto;

import com.team4.api.player.dto.PlayerProfileResponse;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        PlayerProfileResponse player) {
}
