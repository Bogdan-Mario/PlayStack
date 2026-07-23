package com.team4.api.game.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateGameRequest(
        @NotBlank @Size(max = 128) String name,
        @Size(max = 32) String activeVersion,
        @Size(max = 64) String category) {
}
