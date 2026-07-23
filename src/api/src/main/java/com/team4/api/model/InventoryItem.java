package com.team4.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

/**
 * O intrare in inventarul unui jucator: un item detinut intr-o anumita cantitate.
 * Constrangere unica pe (player_id, item_id) => fiecare item apare o singura data,
 * cu cantitatea cumulata.
 */
@Entity
@Table(name = "inventory_items",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_inventory_player_item",
                columnNames = {"player_id", "item_id"}))
public class InventoryItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 36)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @Column(nullable = false)
    private int quantity;

    protected InventoryItem() {
        // necesar pentru JPA
    }

    public InventoryItem(Player player, Item item, int quantity) {
        this.player = player;
        this.item = item;
        this.quantity = quantity;
    }

    public UUID getId() {
        return id;
    }

    public Player getPlayer() {
        return player;
    }

    public Item getItem() {
        return item;
    }

    public int getQuantity() {
        return quantity;
    }

    /** Adauga la cantitatea existenta (acumulare la re-dobandire / cadou). */
    public void addQuantity(int amount) {
        this.quantity += amount;
    }

    /** Scade din cantitatea existenta (ex: la trimiterea unui cadou). */
    public void removeQuantity(int amount) {
        this.quantity -= amount;
    }
}
