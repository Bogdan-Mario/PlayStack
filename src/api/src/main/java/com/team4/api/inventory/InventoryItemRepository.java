package com.team4.api.inventory;

import com.team4.api.model.InventoryItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InventoryItemRepository extends JpaRepository<InventoryItem, UUID> {

    List<InventoryItem> findByPlayerId(UUID playerId);

    Optional<InventoryItem> findByPlayerIdAndItemId(UUID playerId, UUID itemId);

    /** Sterge tot inventarul unui jucator (cleanup la stergerea contului). */
    void deleteByPlayerId(UUID playerId);
}
