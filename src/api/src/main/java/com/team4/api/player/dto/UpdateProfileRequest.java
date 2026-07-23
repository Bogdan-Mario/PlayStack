package com.team4.api.player.dto;

import jakarta.validation.constraints.Size;

/**
 * Campuri de profil editabile. Ambele optionale: doar cele non-null sunt actualizate.
 */
public record UpdateProfileRequest(
        @Size(max = 64) String displayName,
        @Size(max = 255) String avatarUrl) {
}
