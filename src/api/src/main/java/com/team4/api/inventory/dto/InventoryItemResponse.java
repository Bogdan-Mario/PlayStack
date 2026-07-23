package com.team4.api.inventory.dto;

import com.team4.api.model.InventoryItem;

import java.util.UUID;

public record InventoryItemResponse(
        UUID itemId,
        String itemName,
        UUID gameId,
        String gameName,
        int quantity) {

    public static InventoryItemResponse from(InventoryItem entry) {
        return new InventoryItemResponse(
                entry.getItem().getId(),
                entry.getItem().getName(),
                entry.getItem().getGame().getId(),
                entry.getItem().getGame().getName(),
                entry.getQuantity());
    }
}
