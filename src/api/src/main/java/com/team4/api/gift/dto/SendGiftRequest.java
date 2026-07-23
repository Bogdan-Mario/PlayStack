package com.team4.api.gift.dto;

import com.team4.api.model.GiftType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * itemId e necesar pentru type=ITEM (singurul tip suportat momentan), validat
 * in GiftService.
 */
public record SendGiftRequest(
        @NotNull UUID recipientId,
        @NotNull GiftType type,
        UUID itemId,
        @Size(max = 255) String message) {
}
