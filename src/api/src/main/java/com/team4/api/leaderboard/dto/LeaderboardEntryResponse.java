package com.team4.api.leaderboard.dto;

import java.util.UUID;

public record LeaderboardEntryResponse(
        int rank,
        UUID playerId,
        String username,
        long score) {
}
