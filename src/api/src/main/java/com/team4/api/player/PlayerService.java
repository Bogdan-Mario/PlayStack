package com.team4.api.player;

import com.team4.api.common.ApiException;
import com.team4.api.game.GameRepository;
import com.team4.api.gift.GiftRepository;
import com.team4.api.inventory.InventoryItemRepository;
import com.team4.api.leaderboard.PlayerGameScoreRepository;
import com.team4.api.leaderboard.ProgressEventRepository;
import com.team4.api.model.Game;
import com.team4.api.model.Player;
import com.team4.api.model.ProgressEvent;
import com.team4.api.player.dto.AddCoinsRequest;
import com.team4.api.player.dto.AddProgressRequest;
import com.team4.api.player.dto.PlayerProfileResponse;
import com.team4.api.player.dto.PlayerRoleResponse;
import com.team4.api.player.dto.UpdateProfileRequest;
import com.team4.api.player.dto.UpdateRoleRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
public class PlayerService {

    private final PlayerRepository playerRepository;
    private final GameRepository gameRepository;
    private final ProgressEventRepository progressEventRepository;
    private final GiftRepository giftRepository;
    private final InventoryItemRepository inventoryItemRepository;
    private final PlayerGameScoreRepository playerGameScoreRepository;

    public PlayerService(PlayerRepository playerRepository,
                         GameRepository gameRepository,
                         ProgressEventRepository progressEventRepository,
                         GiftRepository giftRepository,
                         InventoryItemRepository inventoryItemRepository,
                         PlayerGameScoreRepository playerGameScoreRepository) {
        this.playerRepository = playerRepository;
        this.gameRepository = gameRepository;
        this.progressEventRepository = progressEventRepository;
        this.giftRepository = giftRepository;
        this.inventoryItemRepository = inventoryItemRepository;
        this.playerGameScoreRepository = playerGameScoreRepository;
    }

    @Transactional(readOnly = true)
    public PlayerProfileResponse getProfileByUsername(String username) {
        return PlayerProfileResponse.from(requireByUsername(username));
    }

    @Transactional(readOnly = true)
    public PlayerProfileResponse getProfileById(UUID id) {
        Player player = playerRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("PLAYER_NOT_FOUND", "Player not found."));
        return PlayerProfileResponse.from(player);
    }

    /** Actualizeaza campurile de profil furnizate (cele null sunt ignorate). */
    @Transactional
    public PlayerProfileResponse updateProfile(String username, UpdateProfileRequest request) {
        Player player = requireByUsername(username);
        return applyProfileUpdate(player, request);
    }

    /**
     * Actualizeaza profilul unui jucator identificat prin id, dar doar daca
     * cel autentificat este chiar acel jucator. Acopera PATCH /players/{id}/profile,
     * adresarea by-id a aceleasi operatii ca PATCH /players/me.
     */
    @Transactional
    public PlayerProfileResponse updateProfileById(UUID id, String requesterUsername, UpdateProfileRequest request) {
        Player player = playerRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("PLAYER_NOT_FOUND", "Player not found."));
        if (!player.getUsername().equals(requesterUsername)) {
            throw ApiException.forbidden("FORBIDDEN", "You can only update your own profile.");
        }
        return applyProfileUpdate(player, request);
    }

    private PlayerProfileResponse applyProfileUpdate(Player player, UpdateProfileRequest request) {
        if (request.displayName() != null) {
            player.setDisplayName(request.displayName());
        }
        if (request.avatarUrl() != null) {
            player.setAvatarUrl(request.avatarUrl());
        }
        return PlayerProfileResponse.from(playerRepository.save(player));
    }

    /**
     * Adauga monede la soldul jucatorului identificat prin id, dar doar daca
     * cel autentificat este chiar acel jucator. Acopera POST /players/{id}/coins.
     */
    @Transactional
    public PlayerProfileResponse addCoinsById(UUID id, String requesterUsername, AddCoinsRequest request) {
        Player player = playerRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("PLAYER_NOT_FOUND", "Player not found."));
        if (!player.getUsername().equals(requesterUsername)) {
            throw ApiException.forbidden("FORBIDDEN", "You can only add coins to your own balance.");
        }
        player.addCoins(request.amount());
        return PlayerProfileResponse.from(playerRepository.save(player));
    }

    /**
     * Acumuleaza progres (XP) si returneaza profilul actualizat.
     * Logheaza si un ProgressEvent (sursa pentru leaderboard-urile filtrate pe
     * perioada); daca request.gameId() e furnizat, evenimentul e legat de acel
     * joc, altfel e progres global.
     */
    @Transactional
    public PlayerProfileResponse addProgress(String username, AddProgressRequest request) {
        Player player = requireByUsername(username);
        player.addXp(request.amount());
        playerRepository.save(player);

        Game game = null;
        if (request.gameId() != null) {
            game = gameRepository.findById(request.gameId())
                    .orElseThrow(() -> ApiException.notFound("GAME_NOT_FOUND", "Game not found."));
        }
        progressEventRepository.save(new ProgressEvent(player, game, request.amount()));

        return PlayerProfileResponse.from(player);
    }

    /**
     * Schimba rolul unui jucator (operatiune de administrare platforma, ADMIN).
     * Acopera promovarea unui PLAYER la DEVELOPER, dar accepta orice rol valid
     * (PLAYER/DEVELOPER/ADMIN), case-insensitive. Rol invalid -> 400 INVALID_ROLE;
     * jucator necunoscut -> 404 PLAYER_NOT_FOUND.
     */
    @Transactional
    public PlayerRoleResponse updateRole(UUID id, UpdateRoleRequest request) {
        Player player = playerRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("PLAYER_NOT_FOUND", "Player not found."));
        Player.Role role;
        try {
            role = Player.Role.valueOf(request.role().trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw ApiException.badRequest("INVALID_ROLE",
                    "Role must be one of PLAYER, DEVELOPER, ADMIN.");
        }
        player.setRole(role);
        return PlayerRoleResponse.from(playerRepository.save(player));
    }

    /**
     * Sterge definitiv un cont (operatiune de administrare platforma, ADMIN).
     * Hard delete: inainte de a sterge randul din `players`, curatam toate
     * datele dependente care il referentiaza (cadouri trimise/primite, inventar,
     * evenimente de progres, scoruri per-joc), altfel constrangerile FK ar bloca
     * stergerea. Nu exista ON DELETE CASCADE la nivel de schema, asa ca facem
     * cleanup-ul explicit aici. Necunoscut -> 404 PLAYER_NOT_FOUND.
     */
    @Transactional
    public void deletePlayer(UUID id) {
        Player player = playerRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("PLAYER_NOT_FOUND", "Player not found."));

        giftRepository.deleteBySenderIdOrReceiverId(id, id);
        inventoryItemRepository.deleteByPlayerId(id);
        progressEventRepository.deleteByPlayerId(id);
        playerGameScoreRepository.deleteByPlayerId(id);

        playerRepository.delete(player);
    }

    private Player requireByUsername(String username) {
        return playerRepository.findByUsername(username)
                .orElseThrow(() -> ApiException.notFound("PLAYER_NOT_FOUND", "Player not found."));
    }
}
