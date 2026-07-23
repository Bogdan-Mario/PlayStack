package com.team4.api.game;

import com.team4.api.common.ApiException;
import com.team4.api.game.dto.CreateGameRequest;
import com.team4.api.game.dto.GameListResponse;
import com.team4.api.game.dto.GameResponse;
import com.team4.api.game.dto.PaginationResponse;
import com.team4.api.model.Game;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

@Service
public class GameService {

    private final GameRepository gameRepository;

    public GameService(GameRepository gameRepository) {
        this.gameRepository = gameRepository;
    }

    public GameListResponse listGames(int page, int pageSize, String category) {
        PageRequest pageRequest = PageRequest.of(page - 1, pageSize);
        Page<Game> result = (category == null || category.isBlank())
                ? gameRepository.findAll(pageRequest)
                : gameRepository.findByCategory(category, pageRequest);
        var items = result.getContent().stream().map(GameResponse::from).toList();
        var pagination = new PaginationResponse(page, pageSize, result.getTotalElements());
        return new GameListResponse(items, pagination);
    }

    public GameResponse createGame(CreateGameRequest request) {
        if (gameRepository.existsByName(request.name())) {
            throw ApiException.conflict("GAME_NAME_TAKEN", "A game with this name already exists.");
        }
        Game game = gameRepository.save(new Game(request.name(), request.activeVersion(), request.category()));
        return GameResponse.from(game);
    }
}
