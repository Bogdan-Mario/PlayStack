package com.team4.api.inventory.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

/**
 * Adauga un item in inventarul jucatorului. `quantity` este optional (implicit 1).
 */
public record AcquireItemRequest(
        @NotNull UUID itemId,
        @Positive Integer quantity) {
}
