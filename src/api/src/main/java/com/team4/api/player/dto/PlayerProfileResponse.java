package com.team4.api.player.dto;

import com.team4.api.model.Player;
import com.team4.api.player.Progression;

import java.util.UUID;

/**
 * Vederea publica a unui jucator. `xp` reprezinta progresul acumulat,
 * iar `level` este derivat din XP (vezi {@link Progression}).
 */
public record PlayerProfileResponse(
        UUID id,
        String username,
        String email,
        String displayName,
        String avatarUrl,
        long xp,
        int level,
        long coins,
        String role) {

    public static PlayerProfileResponse from(Player player) {
        return new PlayerProfileResponse(
                player.getId(),
                player.getUsername(),
                player.getEmail(),
                player.getDisplayName(),
                player.getAvatarUrl(),
                player.getXp(),
                Progression.levelForXp(player.getXp()),
                player.getCoins(),
                player.getRole().name());
    }
}
