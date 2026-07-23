package com.team4.api.leaderboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.team4.api.game.GameRepository;
import com.team4.api.model.Game;
import com.team4.api.model.Player;
import com.team4.api.model.ProgressEvent;
import com.team4.api.player.PlayerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LeaderboardIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private ProgressEventRepository progressEventRepository;

    private String register(String username) throws Exception {
        String response = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"email\":\"" + username
                                + "@example.com\",\"password\":\"S3cur3P@ss\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("accessToken").asText();
    }

    private void addProgress(String token, long amount) throws Exception {
        mockMvc.perform(post("/players/me/progress")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":" + amount + "}"))
                .andExpect(status().isOk());
    }

    private void addProgress(String token, long amount, String gameId) throws Exception {
        mockMvc.perform(post("/players/me/progress")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":" + amount + ",\"gameId\":\"" + gameId + "\"}"))
                .andExpect(status().isOk());
    }

    private void updateScore(String token, String gameId, long score) throws Exception {
        mockMvc.perform(put("/leaderboard/" + gameId + "/score")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":" + score + "}"))
                .andExpect(status().isOk());
    }

    @Test
    void ranksPlayersGloballyByXpDescending() throws Exception {
        String alice = register("lb_alice");
        String bob = register("lb_bob");
        String carol = register("lb_carol");

        addProgress(alice, 100);
        addProgress(bob, 500);
        addProgress(carol, 300);

        mockMvc.perform(get("/leaderboard").header("Authorization", "Bearer " + alice)
                        .param("limit", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").isEmpty())
                .andExpect(jsonPath("$.period").value("all-time"))
                .andExpect(jsonPath("$.entries.length()").value(3))
                .andExpect(jsonPath("$.entries[0].username").value("lb_bob"))
                .andExpect(jsonPath("$.entries[0].rank").value(1))
                .andExpect(jsonPath("$.entries[0].score").value(500))
                .andExpect(jsonPath("$.entries[1].username").value("lb_carol"))
                .andExpect(jsonPath("$.entries[1].rank").value(2))
                .andExpect(jsonPath("$.entries[2].username").value("lb_alice"))
                .andExpect(jsonPath("$.entries[2].rank").value(3));
    }

    @Test
    void ranksPlayersPerGameByStoredScoreSeparatelyFromGlobalXp() throws Exception {
        Game chess = gameRepository.save(new Game("Chess", "1.0.0"));
        Game checkers = gameRepository.save(new Game("Checkers", "1.0.0"));

        String alice = register("lb2_alice");
        String bob = register("lb2_bob");

        updateScore(alice, chess.getId().toString(), 1000);
        updateScore(bob, chess.getId().toString(), 50);
        updateScore(bob, checkers.getId().toString(), 900);

        mockMvc.perform(get("/leaderboard")
                        .header("Authorization", "Bearer " + alice)
                        .param("gameId", chess.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value(chess.getId().toString()))
                .andExpect(jsonPath("$.period").value("all-time"))
                .andExpect(jsonPath("$.entries[0].username").value("lb2_alice"))
                .andExpect(jsonPath("$.entries[0].score").value(1000))
                .andExpect(jsonPath("$.entries[1].username").value("lb2_bob"))
                .andExpect(jsonPath("$.entries[1].score").value(50));

        mockMvc.perform(get("/leaderboard")
                        .header("Authorization", "Bearer " + alice)
                        .param("gameId", checkers.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries.length()").value(1))
                .andExpect(jsonPath("$.entries[0].username").value("lb2_bob"))
                .andExpect(jsonPath("$.entries[0].score").value(900));
    }

    @Test
    void globalLeaderboardStillRanksByXpAndIsUnaffectedByGameScores() throws Exception {
        Game chess = gameRepository.save(new Game("Chess", "1.0.0"));

        String alice = register("lb9_alice");
        String bob = register("lb9_bob");

        addProgress(alice, 500);
        addProgress(bob, 100);
        // bob's huge game score must not influence the global (xp-based) leaderboard
        updateScore(bob, chess.getId().toString(), 9999);

        mockMvc.perform(get("/leaderboard").header("Authorization", "Bearer " + alice))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries[0].username").value("lb9_alice"))
                .andExpect(jsonPath("$.entries[0].score").value(500))
                .andExpect(jsonPath("$.entries[1].username").value("lb9_bob"))
                .andExpect(jsonPath("$.entries[1].score").value(100));
    }

    @Test
    void updatingScoreOverwritesThePreviousValue() throws Exception {
        Game chess = gameRepository.save(new Game("Chess", "1.0.0"));
        String alice = register("lb10_alice");

        updateScore(alice, chess.getId().toString(), 100);
        updateScore(alice, chess.getId().toString(), 40);

        mockMvc.perform(get("/leaderboard")
                        .header("Authorization", "Bearer " + alice)
                        .param("gameId", chess.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries[0].score").value(40));
    }

    @Test
    void updateScoreForUnknownGameReturnsNotFound() throws Exception {
        String alice = register("lb11_alice");

        mockMvc.perform(put("/leaderboard/00000000-0000-0000-0000-000000000000/score")
                        .header("Authorization", "Bearer " + alice)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":10}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("GAME_NOT_FOUND"));
    }

    @Test
    void updateScoreRejectsNegativeValue() throws Exception {
        Game chess = gameRepository.save(new Game("Chess", "1.0.0"));
        String alice = register("lb12_alice");

        mockMvc.perform(put("/leaderboard/" + chess.getId() + "/score")
                        .header("Authorization", "Bearer " + alice)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void updateScoreRequiresAuthentication() throws Exception {
        Game chess = gameRepository.save(new Game("Chess", "1.0.0"));

        mockMvc.perform(put("/leaderboard/" + chess.getId() + "/score")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":10}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void scoreOfZeroIsAccepted() throws Exception {
        Game chess = gameRepository.save(new Game("Chess", "1.0.0"));
        String alice = register("lb_zero");

        updateScore(alice, chess.getId().toString(), 0);

        mockMvc.perform(get("/leaderboard")
                        .header("Authorization", "Bearer " + alice)
                        .param("gameId", chess.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries[0].score").value(0));
    }

    @Test
    void veryLargeScoreIsStored() throws Exception {
        Game chess = gameRepository.save(new Game("Chess", "1.0.0"));
        String alice = register("lb_big");
        long bigScore = 9_000_000_000_000L; // peste limita de int, verifica stocarea ca long

        updateScore(alice, chess.getId().toString(), bigScore);

        mockMvc.perform(get("/leaderboard")
                        .header("Authorization", "Bearer " + alice)
                        .param("gameId", chess.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries[0].score").value(bigScore));
    }

    @Test
    void missingScoreFieldReturnsBadRequest() throws Exception {
        Game chess = gameRepository.save(new Game("Chess", "1.0.0"));
        String alice = register("lb_missing");

        mockMvc.perform(put("/leaderboard/" + chess.getId() + "/score")
                        .header("Authorization", "Bearer " + alice)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void emptyPerGameLeaderboardReturnsNoEntries() throws Exception {
        Game chess = gameRepository.save(new Game("Chess", "1.0.0"));
        String alice = register("lb_empty");

        mockMvc.perform(get("/leaderboard")
                        .header("Authorization", "Bearer " + alice)
                        .param("gameId", chess.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.period").value("all-time"))
                .andExpect(jsonPath("$.entries.length()").value(0));
    }

    @Test
    void tiedScoresBothAppearInPerGameLeaderboard() throws Exception {
        Game chess = gameRepository.save(new Game("Chess", "1.0.0"));
        String alice = register("lb_tie_a");
        String bob = register("lb_tie_b");

        updateScore(alice, chess.getId().toString(), 500);
        updateScore(bob, chess.getId().toString(), 500);

        mockMvc.perform(get("/leaderboard")
                        .header("Authorization", "Bearer " + alice)
                        .param("gameId", chess.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries.length()").value(2))
                .andExpect(jsonPath("$.entries[0].score").value(500))
                .andExpect(jsonPath("$.entries[1].score").value(500))
                .andExpect(jsonPath("$.entries[0].rank").value(1))
                .andExpect(jsonPath("$.entries[1].rank").value(2));
    }

    @Test
    void limitCapsPerGameLeaderboardEntries() throws Exception {
        Game chess = gameRepository.save(new Game("Chess", "1.0.0"));
        String alice = register("lb_cap_a");
        String bob = register("lb_cap_b");
        String carol = register("lb_cap_c");

        updateScore(alice, chess.getId().toString(), 300);
        updateScore(bob, chess.getId().toString(), 200);
        updateScore(carol, chess.getId().toString(), 100);

        mockMvc.perform(get("/leaderboard")
                        .header("Authorization", "Bearer " + alice)
                        .param("gameId", chess.getId().toString())
                        .param("limit", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries.length()").value(2))
                .andExpect(jsonPath("$.entries[0].username").value("lb_cap_a"))
                .andExpect(jsonPath("$.entries[1].username").value("lb_cap_b"));
    }

    @Test
    void scoreUpdateIsScopedPerPlayerNotShared() throws Exception {
        // doi jucatori pe acelasi joc au randuri separate; update-ul unuia nu il afecteaza pe celalalt
        Game chess = gameRepository.save(new Game("Chess", "1.0.0"));
        String alice = register("lb_scope_a");
        String bob = register("lb_scope_b");

        updateScore(alice, chess.getId().toString(), 100);
        updateScore(bob, chess.getId().toString(), 200);
        updateScore(alice, chess.getId().toString(), 150); // doar alice se schimba

        mockMvc.perform(get("/leaderboard")
                        .header("Authorization", "Bearer " + alice)
                        .param("gameId", chess.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries.length()").value(2))
                .andExpect(jsonPath("$.entries[0].username").value("lb_scope_b"))
                .andExpect(jsonPath("$.entries[0].score").value(200))
                .andExpect(jsonPath("$.entries[1].username").value("lb_scope_a"))
                .andExpect(jsonPath("$.entries[1].score").value(150));
    }

    @Test
    void progressWithGameIdAlsoAccumulatesGlobalXp() throws Exception {
        Game chess = gameRepository.save(new Game("Chess", "1.0.0"));
        String alice = register("lb3_alice");

        addProgress(alice, 250, chess.getId().toString());

        mockMvc.perform(get("/players/me").header("Authorization", "Bearer " + alice))
                .andExpect(jsonPath("$.xp").value(250));
    }

    @Test
    void unknownGameIdReturnsNotFoundOnLeaderboard() throws Exception {
        String alice = register("lb4_alice");

        mockMvc.perform(get("/leaderboard")
                        .header("Authorization", "Bearer " + alice)
                        .param("gameId", "00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("GAME_NOT_FOUND"));
    }

    @Test
    void unknownGameIdReturnsNotFoundOnProgress() throws Exception {
        String alice = register("lb5_alice");

        mockMvc.perform(post("/players/me/progress")
                        .header("Authorization", "Bearer " + alice)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":100,\"gameId\":\"00000000-0000-0000-0000-000000000000\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("GAME_NOT_FOUND"));
    }

    @Test
    void leaderboardRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/leaderboard"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void weeklyPeriodExcludesProgressOlderThanSevenDays() throws Exception {
        String alice = register("lb6_alice");
        String bob = register("lb6_bob");

        addProgress(alice, 100);
        addProgress(bob, 50);

        Player bobPlayer = playerRepository.findByUsername("lb6_bob").orElseThrow();
        ProgressEvent oldEvent = progressEventRepository.findAll().stream()
                .filter(e -> e.getPlayer().getId().equals(bobPlayer.getId()))
                .findFirst().orElseThrow();
        oldEvent.setCreatedAt(Instant.now().minus(10, ChronoUnit.DAYS));
        progressEventRepository.save(oldEvent);

        mockMvc.perform(get("/leaderboard")
                        .header("Authorization", "Bearer " + alice)
                        .param("period", "weekly"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.period").value("weekly"))
                .andExpect(jsonPath("$.entries.length()").value(1))
                .andExpect(jsonPath("$.entries[0].username").value("lb6_alice"));
    }

    @Test
    void periodIsAlwaysAllTimeForPerGameLeaderboard() throws Exception {
        Game chess = gameRepository.save(new Game("Chess", "1.0.0"));
        String alice = register("lb7_alice");

        updateScore(alice, chess.getId().toString(), 100);

        // period is meaningless for the per-game leaderboard (a flat score column,
        // no history) - it's ignored and always reported back as all-time.
        mockMvc.perform(get("/leaderboard")
                        .header("Authorization", "Bearer " + alice)
                        .param("gameId", chess.getId().toString())
                        .param("period", "weekly"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value(chess.getId().toString()))
                .andExpect(jsonPath("$.period").value("all-time"))
                .andExpect(jsonPath("$.entries[0].username").value("lb7_alice"))
                .andExpect(jsonPath("$.entries[0].score").value(100));
    }

    @Test
    void invalidPeriodReturnsBadRequest() throws Exception {
        String alice = register("lb8_alice");

        mockMvc.perform(get("/leaderboard")
                        .header("Authorization", "Bearer " + alice)
                        .param("period", "yearly"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PERIOD"));
    }
}
