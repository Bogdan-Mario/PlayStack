package com.team4.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "players")
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 36)
    private UUID id;

    @Column(nullable = false, unique = true, length = 32)
    private String username;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    /** Punctele de experienta / progresul jucatorului. */
    @Column(nullable = false)
    private long xp = 0L;

    /** Nume afisat, editabil de jucator (optional). */
    @Column(name = "display_name", length = 64)
    private String displayName;

    /** URL avatar, editabil de jucator (optional). */
    @Column(name = "avatar_url")
    private String avatarUrl;

    /**
     * Rol pentru autorizare. Roluri separate, fara ierarhie:
     * PLAYER (implicit), DEVELOPER (creare jocuri), ADMIN (administrare
     * platforma, ex: stergerea unui cont). Un ADMIN nu poate crea jocuri si
     * un DEVELOPER nu poate administra platforma - sunt distincte.
     * Coloana e nullable la nivel de schema (nu NOT NULL) ca ALTER TABLE sa nu pice
     * pe randuri vechi fara aceasta coloana; getRole() trateaza null ca PLAYER.
     */
    @Enumerated(EnumType.STRING)
    private Role role = Role.PLAYER;

    /**
     * Soldul de monede al jucatorului. Nu e transferabil intre jucatori
     * (fara cadouri de monede) - se modifica doar via POST /players/{id}/coins.
     * Tip box-uit (`Long`), nu primitiv: Hibernate genereaza coloana ca NOT NULL
     * pentru campuri primitive indiferent de @Column(nullable=...), ceea ce ar
     * sparge ALTER TABLE pe `players` (deja populat) exact ca la `role` anterior.
     * getCoins() trateaza null ca 0.
     */
    @Column(name = "coins")
    private Long coins = 0L;

    /** Cadourile trimise de acest jucator. */
    @OneToMany(mappedBy = "sender")
    private List<Gift> sentGifts = new ArrayList<>();

    /** Cadourile primite de acest jucator. */
    @OneToMany(mappedBy = "receiver")
    private List<Gift> receivedGifts = new ArrayList<>();

    protected Player() {
        // necesar pentru JPA
    }

    public Player(String username, String email, String passwordHash) {
        this.username = username;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    public UUID getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public long getXp() {
        return xp;
    }

    public void setXp(long xp) {
        this.xp = xp;
    }

    /** Acumuleaza progres peste valoarea curenta. */
    public void addXp(long amount) {
        this.xp += amount;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public List<Gift> getSentGifts() {
        return sentGifts;
    }

    public List<Gift> getReceivedGifts() {
        return receivedGifts;
    }

    public Role getRole() {
        return role != null ? role : Role.PLAYER;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public enum Role {
        /** Jucator obisnuit (implicit). */
        PLAYER,
        /** Poate crea jocuri (POST /games) - fostul drept al ADMIN. */
        DEVELOPER,
        /** Administreaza platforma (ex: stergerea unui cont via DELETE /players/{id}). */
        ADMIN
    }

    public long getCoins() {
        return coins != null ? coins : 0L;
    }

    public void setCoins(long coins) {
        this.coins = coins;
    }

    public void addCoins(long amount) {
        this.coins = getCoins() + amount;
    }

    public void removeCoins(long amount) {
        this.coins = getCoins() - amount;
    }
}
