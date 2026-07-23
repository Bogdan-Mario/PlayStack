package com.team4.api.leaderboard;

import java.util.UUID;

/** Proiectie pentru sumele de progres pe o fereastra de timp (folosita in query-uri JPQL). */
public class PeriodScore {

    private final UUID playerId;
    private final String username;
    private final long total;

    public PeriodScore(UUID playerId, String username, Long total) {
        this.playerId = playerId;
        this.username = username;
        this.total = total != null ? total : 0L;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public String getUsername() {
        return username;
    }

    public long getTotal() {
        return total;
    }
}
