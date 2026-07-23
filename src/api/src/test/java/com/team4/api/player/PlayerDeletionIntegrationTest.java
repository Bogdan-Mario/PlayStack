package com.team4.api.player;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.team4.api.game.GameRepository;
import com.team4.api.gift.GiftRepository;
import com.team4.api.inventory.InventoryItemRepository;
import com.team4.api.item.ItemRepository;
import com.team4.api.leaderboard.PlayerGameScoreRepository;
import com.team4.api.leaderboard.ProgressEventRepository;
import com.team4.api.model.Game;
import com.team4.api.model.Gift;
import com.team4.api.model.InventoryItem;
import com.team4.api.model.Item;
import com.team4.api.model.Player;
import com.team4.api.model.PlayerGameScore;
import com.team4.api.model.ProgressEvent;
import com.team4.api.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Acopera DELETE /players/{id} - stergerea unui cont, operatiune de
 * administrare platforma rezervata rolului ADMIN. Verifica autorizarea pe
 * roluri (PLAYER/DEVELOPER respinsi, ADMIN permis) si hard delete-ul cu
 * cleanup al datelor dependente (cadouri, inventar, progres, scoruri).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PlayerDeletionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private GiftRepository giftRepository;

    @Autowired
    private InventoryItemRepository inventoryItemRepository;

    @Autowired
    private ProgressEventRepository progressEventRepository;

    @Autowired
    private PlayerGameScoreRepository playerGameScoreRepository;

    private Player savePlayer(String username, Player.Role role) {
        Player player = new Player(username, username + "@example.com", passwordEncoder.encode("S3cur3P@ss"));
        player.setRole(role);
        return playerRepository.save(player);
    }

    @Test
    void adminCanDeletePlayer() throws Exception {
        Player admin = savePlayer("del_admin", Player.Role.ADMIN);
        Player target = savePlayer("del_target", Player.Role.PLAYER);
        String adminToken = jwtService.generateToken(admin);

        mockMvc.perform(delete("/players/" + target.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        assertFalse(playerRepository.existsById(target.getId()));
    }

    @Test
    void deletingPlayerCascadesToDependentData() throws Exception {
        Player admin = savePlayer("del2_admin", Player.Role.ADMIN);
        Player target = savePlayer("del2_target", Player.Role.PLAYER);
        Player other = savePlayer("del2_other", Player.Role.PLAYER);
        String adminToken = jwtService.generateToken(admin);

        Game game = gameRepository.save(new Game("Chess", "1.0.0"));
        Item item = itemRepository.save(new Item("Golden Pawn", game));

        inventoryItemRepository.save(new InventoryItem(target, item, 3));
        progressEventRepository.save(new ProgressEvent(target, game, 100));
        playerGameScoreRepository.save(new PlayerGameScore(target, game, 500));
        // cadouri in ambele sensuri: target ca expeditor si ca destinatar
        giftRepository.save(new Gift(target, other, item));
        giftRepository.save(new Gift(other, target, item));

        mockMvc.perform(delete("/players/" + target.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        UUID targetId = target.getId();
        assertFalse(playerRepository.existsById(targetId));
        assertTrue(inventoryItemRepository.findByPlayerId(targetId).isEmpty());
        assertTrue(giftRepository.findBySenderIdOrderBySentAtDesc(targetId).isEmpty());
        assertTrue(giftRepository.findByReceiverIdOrderBySentAtDesc(targetId).isEmpty());
        // celalalt jucator si datele lui raman neatinse
        assertTrue(playerRepository.existsById(other.getId()));
    }

    @Test
    void deletingByRegularPlayerIsForbidden() throws Exception {
        Player player = savePlayer("del3_player", Player.Role.PLAYER);
        Player target = savePlayer("del3_target", Player.Role.PLAYER);
        String playerToken = jwtService.generateToken(player);

        mockMvc.perform(delete("/players/" + target.getId())
                        .header("Authorization", "Bearer " + playerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        assertTrue(playerRepository.existsById(target.getId()));
    }

    @Test
    void deletingByDeveloperIsForbidden() throws Exception {
        Player developer = savePlayer("del4_dev", Player.Role.DEVELOPER);
        Player target = savePlayer("del4_target", Player.Role.PLAYER);
        String devToken = jwtService.generateToken(developer);

        mockMvc.perform(delete("/players/" + target.getId())
                        .header("Authorization", "Bearer " + devToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        assertTrue(playerRepository.existsById(target.getId()));
    }

    @Test
    void deletingWithoutTokenIsUnauthorized() throws Exception {
        Player target = savePlayer("del5_target", Player.Role.PLAYER);

        mockMvc.perform(delete("/players/" + target.getId()))
                .andExpect(status().isUnauthorized());

        assertTrue(playerRepository.existsById(target.getId()));
    }

    @Test
    void deletingUnknownPlayerReturnsNotFound() throws Exception {
        Player admin = savePlayer("del6_admin", Player.Role.ADMIN);
        String adminToken = jwtService.generateToken(admin);

        mockMvc.perform(delete("/players/00000000-0000-0000-0000-000000000000")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"));
    }

    @Test
    void adminCanDeleteOwnAccount() throws Exception {
        // nu exista guard impotriva auto-stergerii: un ADMIN isi poate sterge propriul cont
        Player admin = savePlayer("del7_admin", Player.Role.ADMIN);
        String adminToken = jwtService.generateToken(admin);

        mockMvc.perform(delete("/players/" + admin.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        assertFalse(playerRepository.existsById(admin.getId()));
    }

    @Test
    void deletingTheSamePlayerTwiceReturnsNotFoundOnSecondCall() throws Exception {
        Player admin = savePlayer("del8_admin", Player.Role.ADMIN);
        Player target = savePlayer("del8_target", Player.Role.PLAYER);
        String adminToken = jwtService.generateToken(admin);

        mockMvc.perform(delete("/players/" + target.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/players/" + target.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"));
    }
}
