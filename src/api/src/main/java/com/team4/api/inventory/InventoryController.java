package com.team4.api.inventory;

import com.team4.api.inventory.dto.AcquireItemRequest;
import com.team4.api.inventory.dto.InventoryItemResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/players/me/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    /** Inventarul jucatorului autentificat. */
    @GetMapping
    public List<InventoryItemResponse> getMyInventory(Authentication authentication) {
        return inventoryService.getInventory(authentication.getName());
    }

    /** Adauga un item in inventarul propriu; returneaza inventarul actualizat. */
    @PostMapping
    public List<InventoryItemResponse> acquireItem(Authentication authentication,
                                                   @Valid @RequestBody AcquireItemRequest request) {
        return inventoryService.acquire(authentication.getName(), request);
    }
}
