package com.team4.api.gift;

import com.team4.api.gift.dto.GiftResponse;
import com.team4.api.gift.dto.SendGiftRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/gifts")
public class GiftController {

    private final GiftService giftService;

    public GiftController(GiftService giftService) {
        this.giftService = giftService;
    }

    @PostMapping("/send")
    @ResponseStatus(HttpStatus.CREATED)
    public GiftResponse sendGift(Authentication authentication, @Valid @RequestBody SendGiftRequest request) {
        return giftService.sendGift(authentication.getName(), request);
    }

    @GetMapping("/sent")
    public List<GiftResponse> getSentGifts(Authentication authentication) {
        return giftService.getSentGifts(authentication.getName());
    }

    @GetMapping("/received")
    public List<GiftResponse> getReceivedGifts(Authentication authentication) {
        return giftService.getReceivedGifts(authentication.getName());
    }

    @PostMapping("/{id}/accept")
    public GiftResponse acceptGift(Authentication authentication, @PathVariable UUID id) {
        return giftService.acceptGift(authentication.getName(), id);
    }
}
