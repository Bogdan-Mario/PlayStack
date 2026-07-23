package com.team4.api.leaderboard.dto;

import java.util.UUID;

public record GameScoreResponse(
        UUID gameId,
        UUID playerId,
        long score) {
}
