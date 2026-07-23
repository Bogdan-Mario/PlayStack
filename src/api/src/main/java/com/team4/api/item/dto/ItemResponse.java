package com.team4.api.item.dto;

import com.team4.api.model.Item;

import java.util.UUID;

public record ItemResponse(UUID id, String name, UUID gameId, String gameName) {
    public static ItemResponse from(Item item) {
        return new ItemResponse(
                item.getId(),
                item.getName(),
                item.getGame().getId(),
                item.getGame().getName());
    }
}
