package com.team4.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/**
 * O acumulare punctuala de progres (un apel `POST /players/me/progress`),
 * folosita pentru leaderboard-urile filtrate pe perioada (daily/weekly/monthly).
 * `game` e nullable: progresul poate fi global (fara joc asociat).
 * Tabel nou (nu modifica `players`/`games`/`game_scores`), deci fara riscul de
 * migrare ALTER TABLE pe un tabel deja populat.
 */
@Entity
@Table(name = "progress_events")
public class ProgressEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 36)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    private Game game;

    @Column(nullable = false)
    private long amount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ProgressEvent() {
        // necesar pentru JPA
    }

    public ProgressEvent(Player player, Game game, long amount) {
        this.player = player;
        this.game = game;
        this.amount = amount;
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Player getPlayer() {
        return player;
    }

    public Game getGame() {
        return game;
    }

    public long getAmount() {
        return amount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    /** Folosit doar in teste, pentru a simula progres petrecut "in trecut". */
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
