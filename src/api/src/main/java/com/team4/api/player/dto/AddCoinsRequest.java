package com.team4.api.player.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Cerere de adaugare de monede la soldul jucatorului identificat prin id.
 */
public record AddCoinsRequest(
        @NotNull @Positive Long amount) {
}
