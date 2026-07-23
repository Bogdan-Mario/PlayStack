package com.team4.api.player.dto;

import com.team4.api.model.Player;

import java.util.UUID;

/**
 * Raspunsul la schimbarea rolului: confirma noul rol fara a expune rolul in
 * profilul public general (PlayerProfileResponse ramane neschimbat).
 */
public record PlayerRoleResponse(
        UUID id,
        String username,
        String role) {

    public static PlayerRoleResponse from(Player player) {
        return new PlayerRoleResponse(player.getId(), player.getUsername(), player.getRole().name());
    }
}
