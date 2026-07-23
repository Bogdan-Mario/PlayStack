package com.team4.api.item.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Cererea de creare a unui item nou (folosita de ADMIN). Item-ul apartine
 * obligatoriu unui joc existent (gameId).
 */
public record CreateItemRequest(
        @NotBlank @Size(max = 128) String name,
        @NotNull UUID gameId) {
}
