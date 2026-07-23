package com.team4.api.leaderboard.dto;

import java.util.List;
import java.util.UUID;

public record LeaderboardResponse(
        UUID gameId,
        String period,
        List<LeaderboardEntryResponse> entries) {
}
