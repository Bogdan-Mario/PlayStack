package com.team4.api.inventory;

import com.team4.api.common.ApiException;
import com.team4.api.inventory.dto.AcquireItemRequest;
import com.team4.api.inventory.dto.InventoryItemResponse;
import com.team4.api.item.ItemRepository;
import com.team4.api.model.InventoryItem;
import com.team4.api.model.Item;
import com.team4.api.model.Player;
import com.team4.api.player.PlayerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Gestioneaza inventarul jucatorilor. Metoda {@link #addItem} este punctul
 * comun de adaugare, refolosit ulterior de fluxul de cadouri / recompense.
 */
@Service
public class InventoryService {

    private final PlayerRepository playerRepository;
    private final ItemRepository itemRepository;
    private final InventoryItemRepository inventoryItemRepository;

    public InventoryService(PlayerRepository playerRepository,
                            ItemRepository itemRepository,
                            InventoryItemRepository inventoryItemRepository) {
        this.playerRepository = playerRepository;
        this.itemRepository = itemRepository;
        this.inventoryItemRepository = inventoryItemRepository;
    }

    @Transactional(readOnly = true)
    public List<InventoryItemResponse> getInventory(String username) {
        Player player = requirePlayer(username);
        return toResponses(player.getId());
    }

    @Transactional
    public List<InventoryItemResponse> acquire(String username, AcquireItemRequest request) {
        Player player = requirePlayer(username);
        Item item = itemRepository.findById(request.itemId())
                .orElseThrow(() -> ApiException.notFound("ITEM_NOT_FOUND", "Item not found."));
        int quantity = request.quantity() == null ? 1 : request.quantity();
        addItem(player, item, quantity);
        return toResponses(player.getId());
    }

    /** Adauga (sau cumuleaza) un item in inventarul unui jucator. */
    @Transactional
    public void addItem(Player player, Item item, int quantity) {
        InventoryItem entry = inventoryItemRepository
                .findByPlayerIdAndItemId(player.getId(), item.getId())
                .orElseGet(() -> new InventoryItem(player, item, 0));
        entry.addQuantity(quantity);
        inventoryItemRepository.save(entry);
    }

    /** Scade un item din inventarul unui jucator (ex: la trimiterea unui cadou). */
    @Transactional
    public void removeItem(Player player, Item item, int quantity) {
        InventoryItem entry = inventoryItemRepository
                .findByPlayerIdAndItemId(player.getId(), item.getId())
                .orElseThrow(() -> ApiException.badRequest("INSUFFICIENT_ITEM_QUANTITY",
                        "You do not own this item."));
        if (entry.getQuantity() < quantity) {
            throw ApiException.badRequest("INSUFFICIENT_ITEM_QUANTITY",
                    "You do not own enough of this item to send it.");
        }
        entry.removeQuantity(quantity);
        if (entry.getQuantity() == 0) {
            inventoryItemRepository.delete(entry);
        } else {
            inventoryItemRepository.save(entry);
        }
    }

    private List<InventoryItemResponse> toResponses(UUID playerId) {
        return inventoryItemRepository.findByPlayerId(playerId).stream()
                .map(InventoryItemResponse::from)
                .toList();
    }

    private Player requirePlayer(String username) {
        return playerRepository.findByUsername(username)
                .orElseThrow(() -> ApiException.notFound("PLAYER_NOT_FOUND", "Player not found."));
    }
}
