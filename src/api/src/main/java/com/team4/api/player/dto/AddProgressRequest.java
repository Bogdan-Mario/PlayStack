package com.team4.api.player.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

/**
 * Cerere de acumulare de progres. `amount` este XP-ul adaugat la totalul curent.
 * `gameId` e optional: daca e furnizat, evenimentul de progres e legat de
 * acel joc (audit/atribuire XP per joc); nu mai influenteaza leaderboard-ul
 * per-joc, care acum citeste direct din PlayerGameScore.
 */
public record AddProgressRequest(
        @NotNull @Positive Long amount,
        UUID gameId) {
}
