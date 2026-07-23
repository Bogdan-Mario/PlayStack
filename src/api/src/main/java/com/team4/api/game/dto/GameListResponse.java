package com.team4.api.game.dto;

import java.util.List;

public record GameListResponse(List<GameResponse> items, PaginationResponse pagination) {
}
