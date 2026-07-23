package com.team4.api.leaderboard.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record UpdateScoreRequest(
        @NotNull @PositiveOrZero Long score) {
}
