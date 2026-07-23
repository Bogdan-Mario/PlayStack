package com.team4.api.game;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.team4.api.model.Game;
import com.team4.api.model.Player;
import com.team4.api.player.PlayerRepository;
import com.team4.api.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class GameListIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private String token;

    @BeforeEach
    void registerPlayer() throws Exception {
        String response = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"games_user","email":"games_user@example.com","password":"S3cur3P@ss"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        token = objectMapper.readTree(response).get("accessToken").asText();
    }

    @Test
    void listsGamesWithPagination() throws Exception {
        gameRepository.save(new Game("Chess", "1.0.0"));
        gameRepository.save(new Game("Space Raiders", "1.4.2"));

        mockMvc.perform(get("/games").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.pagination.page").value(1))
                .andExpect(jsonPath("$.pagination.pageSize").value(20))
                .andExpect(jsonPath("$.pagination.total").value(2));
    }

    @Test
    void respectsPageAndPageSizeParameters() throws Exception {
        gameRepository.save(new Game("Chess", "1.0.0"));
        gameRepository.save(new Game("Space Raiders", "1.4.2"));
        gameRepository.save(new Game("Puzzle Quest", "2.0.0"));

        mockMvc.perform(get("/games?page=2&pageSize=2").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.pagination.page").value(2))
                .andExpect(jsonPath("$.pagination.pageSize").value(2))
                .andExpect(jsonPath("$.pagination.total").value(3));
    }

    @Test
    void requiresAuthentication() throws Exception {
        mockMvc.perform(get("/games"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void creatingGameWithRegularPlayerTokenIsForbidden() throws Exception {
        mockMvc.perform(post("/games")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Space Raiders","activeVersion":"1.0.0"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void creatingGameWithoutTokenIsUnauthorized() throws Exception {
        mockMvc.perform(post("/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Space Raiders","activeVersion":"1.0.0"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void creatingGameWithDeveloperTokenSucceeds() throws Exception {
        Player developer = new Player("games_dev", "games_dev@example.com", passwordEncoder.encode("S3cur3P@ss"));
        developer.setRole(Player.Role.DEVELOPER);
        playerRepository.save(developer);
        String devToken = jwtService.generateToken(developer);

        mockMvc.perform(post("/games")
                        .header("Authorization", "Bearer " + devToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Space Raiders","activeVersion":"1.0.0","category":"arcade"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Space Raiders"))
                .andExpect(jsonPath("$.activeVersion").value("1.0.0"))
                .andExpect(jsonPath("$.category").value("arcade"));
    }

    @Test
    void creatingGameWithAdminTokenIsForbidden() throws Exception {
        // Roluri separate: ADMIN administreaza platforma, dar NU creeaza jocuri.
        Player admin = new Player("games_admin", "games_admin@example.com", passwordEncoder.encode("S3cur3P@ss"));
        admin.setRole(Player.Role.ADMIN);
        playerRepository.save(admin);
        String adminToken = jwtService.generateToken(admin);

        mockMvc.perform(post("/games")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Space Raiders","activeVersion":"1.0.0"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void listedGamesIncludeCategoryField() throws Exception {
        gameRepository.save(new Game("Chess", "1.0.0", "strategy"));

        mockMvc.perform(get("/games").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].category").value("strategy"));
    }

    @Test
    void categoryFilterOnlyReturnsMatchingGames() throws Exception {
        gameRepository.save(new Game("Space Raiders", "1.0.0", "arcade"));
        gameRepository.save(new Game("Chess", "1.0.0", "strategy"));
        gameRepository.save(new Game("Pac Attack", "2.0.0", "arcade"));

        mockMvc.perform(get("/games?category=arcade").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.pagination.total").value(2))
                .andExpect(jsonPath("$.items[0].category").value("arcade"))
                .andExpect(jsonPath("$.items[1].category").value("arcade"));
    }

    @Test
    void categoryFilterWithNoMatchesReturnsEmptyList() throws Exception {
        gameRepository.save(new Game("Chess", "1.0.0", "strategy"));

        mockMvc.perform(get("/games?category=arcade").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.pagination.total").value(0));
    }
}
