package com.team4.api.gift;

import com.team4.api.common.ApiException;
import com.team4.api.gift.dto.GiftResponse;
import com.team4.api.gift.dto.SendGiftRequest;
import com.team4.api.inventory.InventoryService;
import com.team4.api.item.ItemRepository;
import com.team4.api.model.Gift;
import com.team4.api.model.GiftStatus;
import com.team4.api.model.Item;
import com.team4.api.model.Player;
import com.team4.api.player.PlayerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class GiftService {

    private final GiftRepository giftRepository;
    private final PlayerRepository playerRepository;
    private final ItemRepository itemRepository;
    private final InventoryService inventoryService;

    public GiftService(GiftRepository giftRepository,
                       PlayerRepository playerRepository,
                       ItemRepository itemRepository,
                       InventoryService inventoryService) {
        this.giftRepository = giftRepository;
        this.playerRepository = playerRepository;
        this.itemRepository = itemRepository;
        this.inventoryService = inventoryService;
    }

    /** Trimite un cadou (item detinut, sau monede) catre un alt jucator. */
    @Transactional
    public GiftResponse sendGift(String senderUsername, SendGiftRequest request) {
        Player sender = playerRepository.findByUsername(senderUsername)
                .orElseThrow(() -> ApiException.notFound("PLAYER_NOT_FOUND", "Player not found."));

        if (sender.getId().equals(request.recipientId())) {
            throw ApiException.badRequest("CANNOT_GIFT_SELF", "You cannot send a gift to yourself.");
        }

        Player receiver = playerRepository.findById(request.recipientId())
                .orElseThrow(() -> ApiException.notFound("RECEIVER_NOT_FOUND", "Recipient not found."));

        Gift gift = sendItemGift(sender, receiver, request);

        return GiftResponse.from(giftRepository.save(gift));
    }

    private Gift sendItemGift(Player sender, Player receiver, SendGiftRequest request) {
        if (request.itemId() == null) {
            throw ApiException.badRequest("ITEM_ID_REQUIRED", "itemId is required for ITEM gifts.");
        }
        Item item = itemRepository.findById(request.itemId())
                .orElseThrow(() -> ApiException.notFound("ITEM_NOT_FOUND", "Item not found."));

        inventoryService.removeItem(sender, item, 1);
        inventoryService.addItem(receiver, item, 1);
        return new Gift(sender, receiver, item);
    }

    /** Cadourile trimise de jucatorul autentificat. */
    @Transactional(readOnly = true)
    public List<GiftResponse> getSentGifts(String username) {
        Player player = requirePlayer(username);
        return giftRepository.findBySenderIdOrderBySentAtDesc(player.getId()).stream()
                .map(GiftResponse::from)
                .toList();
    }

    /** Cadourile primite de jucatorul autentificat. */
    @Transactional(readOnly = true)
    public List<GiftResponse> getReceivedGifts(String username) {
        Player player = requirePlayer(username);
        return giftRepository.findByReceiverIdOrderBySentAtDesc(player.getId()).stream()
                .map(GiftResponse::from)
                .toList();
    }

    /** Confirma primirea unui cadou (SENT -> ACCEPTED). Doar destinatarul poate accepta. */
    @Transactional
    public GiftResponse acceptGift(String username, UUID giftId) {
        Player player = requirePlayer(username);
        Gift gift = giftRepository.findById(giftId)
                .orElseThrow(() -> ApiException.notFound("GIFT_NOT_FOUND", "Gift not found."));

        if (!gift.getReceiver().getId().equals(player.getId())) {
            throw ApiException.forbidden("FORBIDDEN", "Only the recipient can accept this gift.");
        }
        if (gift.getStatus() == GiftStatus.ACCEPTED) {
            throw ApiException.conflict("GIFT_ALREADY_ACCEPTED", "This gift has already been accepted.");
        }

        gift.setStatus(GiftStatus.ACCEPTED);
        return GiftResponse.from(giftRepository.save(gift));
    }

    private Player requirePlayer(String username) {
        return playerRepository.findByUsername(username)
                .orElseThrow(() -> ApiException.notFound("PLAYER_NOT_FOUND", "Player not found."));
    }
}
