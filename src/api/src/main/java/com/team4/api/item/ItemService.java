package com.team4.api.item;

import com.team4.api.common.ApiException;
import com.team4.api.game.GameRepository;
import com.team4.api.item.dto.CreateItemRequest;
import com.team4.api.item.dto.ItemResponse;
import com.team4.api.model.Game;
import com.team4.api.model.Item;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ItemService {

    private final ItemRepository itemRepository;
    private final GameRepository gameRepository;

    public ItemService(ItemRepository itemRepository, GameRepository gameRepository) {
        this.itemRepository = itemRepository;
        this.gameRepository = gameRepository;
    }

    /**
     * Creeaza un item nou legat de un joc existent (operatiune de administrare,
     * ADMIN). Joc inexistent -> 404 GAME_NOT_FOUND.
     */
    @Transactional
    public ItemResponse createItem(CreateItemRequest request) {
        Game game = gameRepository.findById(request.gameId())
                .orElseThrow(() -> ApiException.notFound("GAME_NOT_FOUND", "Game not found."));
        Item item = itemRepository.save(new Item(request.name(), game));
        return ItemResponse.from(item);
    }
}
