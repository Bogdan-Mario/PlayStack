package com.team4.api.player;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.team4.api.game.GameRepository;
import com.team4.api.item.ItemRepository;
import com.team4.api.model.Game;
import com.team4.api.model.Item;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Acopera Player Profile & Progress peste stiva reala (security + JWT + JPA pe H2):
 * actualizare profil, acumulare XP cu level derivat, si inventar de iteme.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional // fiecare test ruleaza izolat si face rollback (DB H2 partajata intre teste)
class ProfileProgressIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private PlayerRepository playerRepository;

    private String token;

    @BeforeEach
    void registerPlayer() throws Exception {
        String response = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"progress_user","email":"progress_user@example.com","password":"S3cur3P@ss"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        token = objectMapper.readTree(response).get("accessToken").asText();
    }

    @Test
    void updatesProfileFields() throws Exception {
        mockMvc.perform(patch("/players/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName":"Pro Gamer","avatarUrl":"https://img/avatar.png"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Pro Gamer"))
                .andExpect(jsonPath("$.avatarUrl").value("https://img/avatar.png"));

        // schimbarea persista
        mockMvc.perform(get("/players/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Pro Gamer"));
    }

    @Test
    void accumulatesProgressAndDerivesLevel() throws Exception {
        // start: xp 0, level 1
        mockMvc.perform(get("/players/me").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.xp").value(0))
                .andExpect(jsonPath("$.level").value(1));

        // +1500 XP => level 2 (1000 XP / nivel)
        mockMvc.perform(post("/players/me/progress")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount":1500}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.xp").value(1500))
                .andExpect(jsonPath("$.level").value(2));

        // mai adaugam 600 => 2100 XP, level 3
        mockMvc.perform(post("/players/me/progress")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount":600}
                                """))
                .andExpect(jsonPath("$.xp").value(2100))
                .andExpect(jsonPath("$.level").value(3));
    }

    @Test
    void rejectsNonPositiveProgress() throws Exception {
        mockMvc.perform(post("/players/me/progress")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount":0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void acquiresItemsIntoInventoryAndStacksQuantity() throws Exception {
        Game game = gameRepository.save(new Game("Chess", "1.0.0"));
        Item item = itemRepository.save(new Item("Golden Pawn", game));

        // inventar gol initial
        mockMvc.perform(get("/players/me/inventory").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // dobandim 2 bucati
        mockMvc.perform(post("/players/me/inventory")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\":\"" + item.getId() + "\",\"quantity\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].itemName").value("Golden Pawn"))
                .andExpect(jsonPath("$[0].gameName").value("Chess"))
                .andExpect(jsonPath("$[0].quantity").value(2));

        // mai dobandim 3 din acelasi item => se cumuleaza la 5
        mockMvc.perform(post("/players/me/inventory")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\":\"" + item.getId() + "\",\"quantity\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].quantity").value(5));
    }

    @Test
    void acquiringUnknownItemReturnsNotFound() throws Exception {
        mockMvc.perform(post("/players/me/inventory")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"itemId":"00000000-0000-0000-0000-000000000000","quantity":1}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ITEM_NOT_FOUND"));
    }

    @Test
    void patchByIdReflectsOnGet() throws Exception {
        var me = objectMapper.readTree(mockMvc.perform(get("/players/me")
                        .header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getContentAsString());
        String id = me.get("id").asText();

        mockMvc.perform(patch("/players/" + id + "/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName":"Verified 8560"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Verified 8560"));

        mockMvc.perform(get("/players/" + id + "/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Verified 8560"));
    }

    @Test
    void patchByIdRequiresAuthentication() throws Exception {
        var me = objectMapper.readTree(mockMvc.perform(get("/players/me")
                        .header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getContentAsString());
        String id = me.get("id").asText();

        mockMvc.perform(patch("/players/" + id + "/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName":"Hacker"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void patchByIdForAnotherPlayerIsForbidden() throws Exception {
        String otherResponse = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"progress_user2","email":"progress_user2@example.com","password":"S3cur3P@ss"}
                                """))
                .andReturn().getResponse().getContentAsString();
        String otherToken = objectMapper.readTree(otherResponse).get("accessToken").asText();
        var other = objectMapper.readTree(mockMvc.perform(get("/players/me")
                        .header("Authorization", "Bearer " + otherToken))
                .andReturn().getResponse().getContentAsString());
        String otherId = other.get("id").asText();

        mockMvc.perform(patch("/players/" + otherId + "/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName":"Hijacked"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void patchByIdForUnknownPlayerReturnsNotFound() throws Exception {
        mockMvc.perform(patch("/players/00000000-0000-0000-0000-000000000000/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName":"Ghost"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"));
    }
}
