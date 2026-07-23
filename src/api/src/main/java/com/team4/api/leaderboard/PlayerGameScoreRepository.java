package com.team4.api.leaderboard;

import com.team4.api.model.PlayerGameScore;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PlayerGameScoreRepository extends JpaRepository<PlayerGameScore, UUID> {

    Optional<PlayerGameScore> findByPlayerIdAndGameId(UUID playerId, UUID gameId);

    List<PlayerGameScore> findByGameIdOrderByScoreDesc(UUID gameId, Pageable pageable);

    /** Sterge toate scorurile per-joc ale unui jucator (cleanup la stergerea contului). */
    void deleteByPlayerId(UUID playerId);
}
