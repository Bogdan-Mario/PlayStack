package com.team4.api.gift.dto;

import com.team4.api.model.Gift;
import com.team4.api.model.GiftStatus;
import com.team4.api.model.GiftType;

import java.time.Instant;
import java.util.UUID;

public record GiftResponse(
        UUID id,
        UUID senderId,
        UUID recipientId,
        GiftType type,
        UUID itemId,
        String itemName,
        GiftStatus status,
        Instant sentAt) {

    public static GiftResponse from(Gift gift) {
        return new GiftResponse(
                gift.getId(),
                gift.getSender().getId(),
                gift.getReceiver().getId(),
                gift.getType(),
                gift.getItem() != null ? gift.getItem().getId() : null,
                gift.getItem() != null ? gift.getItem().getName() : null,
                gift.getStatus(),
                gift.getSentAt());
    }
}
