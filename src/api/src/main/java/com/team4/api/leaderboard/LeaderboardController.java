package com.team4.api.leaderboard;

import com.team4.api.leaderboard.dto.GameScoreResponse;
import com.team4.api.leaderboard.dto.LeaderboardResponse;
import com.team4.api.leaderboard.dto.UpdateScoreRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/leaderboard")
@Validated
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    public LeaderboardController(LeaderboardService leaderboardService) {
        this.leaderboardService = leaderboardService;
    }

    @GetMapping
    public LeaderboardResponse getLeaderboard(
            @RequestParam(required = false) UUID gameId,
            @RequestParam(defaultValue = "50") @Min(1) @Max(100) int limit,
            @RequestParam(required = false) String period) {
        return leaderboardService.getLeaderboard(gameId, limit, period);
    }

    @PutMapping("/{gameId}/score")
    public GameScoreResponse updateScore(@PathVariable UUID gameId,
                                         Authentication authentication,
                                         @Valid @RequestBody UpdateScoreRequest request) {
        return leaderboardService.updateScore(gameId, authentication.getName(), request);
    }
}
