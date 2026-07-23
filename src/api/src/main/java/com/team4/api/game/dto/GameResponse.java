package com.team4.api.game.dto;

import com.team4.api.model.Game;

import java.util.UUID;

public record GameResponse(UUID id, String name, String activeVersion, String category) {
    public static GameResponse from(Game game) {
        return new GameResponse(game.getId(), game.getName(), game.getActiveVersion(), game.getCategory());
    }
}
