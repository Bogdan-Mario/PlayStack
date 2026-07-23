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
import jakarta.persistence.UniqueConstraint;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/**
 * Scorul curent al unui jucator pe un joc anume - o singura valoare,
 * fara istoric/calcul, setata direct prin PUT /leaderboard/{gameId}/score
 * (SDK-ul jocului trimite scorul, indiferent cum a fost obtinut). Sta la baza
 * leaderboard-ului per-joc (ordonat descrescator dupa `score`).
 * Tabel nou (nu modifica `players`/`games`), deci fara riscul de migrare
 * ALTER TABLE pe un tabel deja populat - poate folosi tipuri primitive si
 * NOT NULL in siguranta.
 */
@Entity
@Table(name = "player_game_scores", uniqueConstraints = @UniqueConstraint(columnNames = {"player_id", "game_id"}))
public class PlayerGameScore {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 36)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "game_id", nullable = false)
    private Game game;

    @Column(nullable = false)
    private long score;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PlayerGameScore() {
        // necesar pentru JPA
    }

    public PlayerGameScore(Player player, Game game, long score) {
        this.player = player;
        this.game = game;
        this.score = score;
        this.updatedAt = Instant.now();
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

    public long getScore() {
        return score;
    }

    /** Suprascrie scorul curent - update mereu in valoarea trimisa, fara calcul. */
    public void setScore(long score) {
        this.score = score;
        this.updatedAt = Instant.now();
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
