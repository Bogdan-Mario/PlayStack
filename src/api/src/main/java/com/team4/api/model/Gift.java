package com.team4.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "gifts")
public class Gift {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 36)
    private UUID id;

    /** Jucatorul care trimite cadoul. Coloana FK: sender_id. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id", nullable = false)
    private Player sender;

    /** Jucatorul care primeste cadoul. Coloana FK: receiver_id. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receiver_id", nullable = false)
    private Player receiver;

    /** Item-ul oferit (doar pentru type=ITEM). Coloana FK: item_id, nullable. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id")
    private Item item;

    /**
     * Tipul cadoului. Coloana nullable la nivel de schema (acelasi motiv ca `role`
     * pe Player) ca ALTER TABLE sa nu pice pe `gifts` deja populat; getType()
     * trateaza null ca ITEM (toate cadourile existente erau, de facto, iteme).
     */
    @Enumerated(EnumType.STRING)
    private GiftType type = GiftType.ITEM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private GiftStatus status = GiftStatus.SENT;

    /**
     * Momentul trimiterii. Coloana nullable la nivel de schema (nu NOT NULL) ca
     * ALTER TABLE sa nu pice pe randuri vechi atunci cand acest camp e adaugat
     * la un tabel `gifts` deja populat; valoarea e mereu setata in constructor.
     */
    @Column(name = "sent_at")
    private Instant sentAt;

    protected Gift() {
        // necesar pentru JPA
    }

    public Gift(Player sender, Player receiver, Item item) {
        this.sender = sender;
        this.receiver = receiver;
        this.item = item;
        this.type = GiftType.ITEM;
        this.status = GiftStatus.SENT;
        this.sentAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Player getSender() {
        return sender;
    }

    public void setSender(Player sender) {
        this.sender = sender;
    }

    public Player getReceiver() {
        return receiver;
    }

    public void setReceiver(Player receiver) {
        this.receiver = receiver;
    }

    public Item getItem() {
        return item;
    }

    public void setItem(Item item) {
        this.item = item;
    }

    public GiftStatus getStatus() {
        return status;
    }

    public void setStatus(GiftStatus status) {
        this.status = status;
    }

    public Instant getSentAt() {
        return sentAt;
    }

    public GiftType getType() {
        return type != null ? type : GiftType.ITEM;
    }

    public void setType(GiftType type) {
        this.type = type;
    }
}
