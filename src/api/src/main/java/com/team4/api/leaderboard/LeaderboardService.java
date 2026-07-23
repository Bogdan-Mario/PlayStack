package com.team4.api.leaderboard;

import com.team4.api.common.ApiException;
import com.team4.api.game.GameRepository;
import com.team4.api.leaderboard.dto.GameScoreResponse;
import com.team4.api.leaderboard.dto.LeaderboardEntryResponse;
import com.team4.api.leaderboard.dto.LeaderboardResponse;
import com.team4.api.leaderboard.dto.UpdateScoreRequest;
import com.team4.api.model.Game;
import com.team4.api.model.Player;
import com.team4.api.model.PlayerGameScore;
import com.team4.api.player.PlayerRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.ToLongFunction;

@Service
public class LeaderboardService {

    /** Folosit ca limita inferioara pentru ALL_TIME, ca sa nu filtreze niciun eveniment. */
    private static final Instant BEGINNING_OF_TIME = Instant.EPOCH;

    private final PlayerRepository playerRepository;
    private final GameRepository gameRepository;
    private final ProgressEventRepository progressEventRepository;
    private final PlayerGameScoreRepository playerGameScoreRepository;

    public LeaderboardService(PlayerRepository playerRepository,
                              GameRepository gameRepository,
                              ProgressEventRepository progressEventRepository,
                              PlayerGameScoreRepository playerGameScoreRepository) {
        this.playerRepository = playerRepository;
        this.gameRepository = gameRepository;
        this.progressEventRepository = progressEventRepository;
        this.playerGameScoreRepository = playerGameScoreRepository;
    }

    /**
     * Fara gameId: clasament global, scor = XP. Fara period (sau
     * period=all-time): foloseste totalurile curente (Player.xp - aceeasi
     * sursa ca PlayerProfile.xp). Cu period (daily/weekly/monthly): suma
     * XP-ului din ProgressEvent in fereastra glisanta respectiva.
     * Cu gameId: clasament per-joc, scor = valoarea curenta din
     * PlayerGameScore (setata direct prin PUT /leaderboard/{gameId}/score,
     * fara niciun calcul) - `period` nu se aplica aici, e mereu "curent".
     */
    @Transactional(readOnly = true)
    public LeaderboardResponse getLeaderboard(UUID gameId, int limit, String periodParam) {
        LeaderboardPeriod period = LeaderboardPeriod.fromQueryParam(periodParam);
        Pageable pageable = PageRequest.of(0, limit);

        if (gameId != null && !gameRepository.existsById(gameId)) {
            throw ApiException.notFound("GAME_NOT_FOUND", "Game not found.");
        }

        if (gameId != null) {
            List<LeaderboardEntryResponse> entries = rank(
                    playerGameScoreRepository.findByGameIdOrderByScoreDesc(gameId, pageable),
                    s -> s.getPlayer().getId(), s -> s.getPlayer().getUsername(), PlayerGameScore::getScore);
            return new LeaderboardResponse(gameId, LeaderboardPeriod.ALL_TIME.value(), entries);
        }

        List<LeaderboardEntryResponse> entries = period == LeaderboardPeriod.ALL_TIME
                ? rank(playerRepository.findAllByOrderByXpDesc(pageable),
                        Player::getId, Player::getUsername, Player::getXp)
                : rank(progressEventRepository.sumGlobalSince(since(period), pageable),
                        PeriodScore::getPlayerId, PeriodScore::getUsername, PeriodScore::getTotal);

        return new LeaderboardResponse(gameId, period.value(), entries);
    }

    /**
     * Suprascrie scorul jucatorului autentificat pentru un joc (folosit de SDK-ul
     * jocului). Mereu overwrite, fara calcul - prima trimitere creeaza randul.
     */
    @Transactional
    public GameScoreResponse updateScore(UUID gameId, String username, UpdateScoreRequest request) {
        Game game = gameRepository.findById(gameId)
                .orElseThrow(() -> ApiException.notFound("GAME_NOT_FOUND", "Game not found."));
        Player player = playerRepository.findByUsername(username)
                .orElseThrow(() -> ApiException.notFound("PLAYER_NOT_FOUND", "Player not found."));

        PlayerGameScore entry = playerGameScoreRepository.findByPlayerIdAndGameId(player.getId(), gameId)
                .orElseGet(() -> new PlayerGameScore(player, game, 0));
        entry.setScore(request.score());
        playerGameScoreRepository.save(entry);

        return new GameScoreResponse(gameId, player.getId(), entry.getScore());
    }

    private Instant since(LeaderboardPeriod period) {
        return Instant.now().minus(period.window());
    }

    private <T> List<LeaderboardEntryResponse> rank(List<T> ordered,
                                                     Function<T, UUID> id,
                                                     Function<T, String> username,
                                                     ToLongFunction<T> score) {
        List<LeaderboardEntryResponse> entries = new ArrayList<>(ordered.size());
        for (int i = 0; i < ordered.size(); i++) {
            T item = ordered.get(i);
            entries.add(new LeaderboardEntryResponse(i + 1, id.apply(item), username.apply(item), score.applyAsLong(item)));
        }
        return entries;
    }
}
