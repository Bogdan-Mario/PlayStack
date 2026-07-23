package com.team4.api.item;

import com.team4.api.game.GameRepository;
import com.team4.api.model.Game;
import com.team4.api.model.Player;
import com.team4.api.player.PlayerRepository;
import com.team4.api.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Acopera POST /items - crearea de iteme, operatiune de administrare rezervata
 * rolului ADMIN. Verifica crearea reusita, autorizarea pe roluri si erorile
 * (joc inexistent, validare).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ItemCreationIntegrationTest {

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

    private String token(String username, Player.Role role) {
        Player player = new Player(username, username + "@example.com", passwordEncoder.encode("S3cur3P@ss"));
        player.setRole(role);
        return jwtService.generateToken(playerRepository.save(player));
    }

    @Test
    void adminCanCreateItem() throws Exception {
        String adminToken = token("item_admin", Player.Role.ADMIN);
        Game game = gameRepository.save(new Game("Chess", "1.0.0"));

        mockMvc.perform(post("/items")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Golden Pawn\",\"gameId\":\"" + game.getId() + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.name").value("Golden Pawn"))
                .andExpect(jsonPath("$.gameId").value(game.getId().toString()))
                .andExpect(jsonPath("$.gameName").value("Chess"));
    }

    @Test
    void creatingItemForUnknownGameReturnsNotFound() throws Exception {
        String adminToken = token("item2_admin", Player.Role.ADMIN);

        mockMvc.perform(post("/items")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Ghost Sword\",\"gameId\":\"00000000-0000-0000-0000-000000000000\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("GAME_NOT_FOUND"));
    }

    @Test
    void regularPlayerCannotCreateItem() throws Exception {
        String playerToken = token("item3_player", Player.Role.PLAYER);
        Game game = gameRepository.save(new Game("Chess", "1.0.0"));

        mockMvc.perform(post("/items")
                        .header("Authorization", "Bearer " + playerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Golden Pawn\",\"gameId\":\"" + game.getId() + "\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void developerCannotCreateItem() throws Exception {
        String devToken = token("item4_dev", Player.Role.DEVELOPER);
        Game game = gameRepository.save(new Game("Chess", "1.0.0"));

        mockMvc.perform(post("/items")
                        .header("Authorization", "Bearer " + devToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Golden Pawn\",\"gameId\":\"" + game.getId() + "\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void creatingItemWithoutTokenIsUnauthorized() throws Exception {
        Game game = gameRepository.save(new Game("Chess", "1.0.0"));

        mockMvc.perform(post("/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Golden Pawn\",\"gameId\":\"" + game.getId() + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void creatingItemWithBlankNameReturnsValidationError() throws Exception {
        String adminToken = token("item5_admin", Player.Role.ADMIN);
        Game game = gameRepository.save(new Game("Chess", "1.0.0"));

        mockMvc.perform(post("/items")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"gameId\":\"" + game.getId() + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void creatingItemWithoutGameIdReturnsValidationError() throws Exception {
        String adminToken = token("item6_admin", Player.Role.ADMIN);

        mockMvc.perform(post("/items")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Golden Pawn\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void creatingItemWithMalformedGameIdReturnsBadRequest() throws Exception {
        String adminToken = token("item7_admin", Player.Role.ADMIN);

        mockMvc.perform(post("/items")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Golden Pawn\",\"gameId\":\"not-a-uuid\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void creatingItemWithOverlongNameReturnsValidationError() throws Exception {
        String adminToken = token("item8_admin", Player.Role.ADMIN);
        Game game = gameRepository.save(new Game("Chess", "1.0.0"));
        String longName = "x".repeat(129); // peste maxLength=128

        mockMvc.perform(post("/items")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + longName + "\",\"gameId\":\"" + game.getId() + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void nonAdminWithInvalidBodyStillGetsForbiddenNotValidationError() throws Exception {
        // Autorizarea ruleaza in filter chain inaintea validarii body-ului:
        // un rol gresit primeste 403, NU 400, chiar daca body-ul e invalid.
        String playerToken = token("item_prec_player", Player.Role.PLAYER);

        mockMvc.perform(post("/items")
                        .header("Authorization", "Bearer " + playerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}")) // lipsa gameId + nume gol
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void duplicateItemNamesAreAllowed() throws Exception {
        String adminToken = token("item9_admin", Player.Role.ADMIN);
        Game game = gameRepository.save(new Game("Chess", "1.0.0"));
        String body = "{\"name\":\"Golden Pawn\",\"gameId\":\"" + game.getId() + "\"}";

        mockMvc.perform(post("/items").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        // niciun unique constraint pe nume - al doilea item cu acelasi nume e permis
        mockMvc.perform(post("/items").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }
}
