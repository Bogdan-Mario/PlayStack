package com.team4.api.leaderboard;

import com.team4.api.model.ProgressEvent;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ProgressEventRepository extends JpaRepository<ProgressEvent, UUID> {

    @Query("SELECT new com.team4.api.leaderboard.PeriodScore(pe.player.id, pe.player.username, SUM(pe.amount)) "
            + "FROM ProgressEvent pe "
            + "WHERE pe.createdAt >= :since "
            + "GROUP BY pe.player.id, pe.player.username "
            + "ORDER BY SUM(pe.amount) DESC")
    List<PeriodScore> sumGlobalSince(@Param("since") Instant since, Pageable pageable);

    /** Sterge toate evenimentele de progres ale unui jucator (cleanup la stergerea contului). */
    void deleteByPlayerId(UUID playerId);
}
