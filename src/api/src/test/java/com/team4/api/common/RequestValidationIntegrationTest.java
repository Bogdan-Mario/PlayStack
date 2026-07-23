package com.team4.api.common;

import com.fasterxml.jackson.databind.ObjectMapper;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Probeaza tratarea consistenta a intrarilor invalide care nu trec prin
 * bean-validation pe body: parametri de query in afara limitelor (@Min/@Max ->
 * ConstraintViolationException), UUID-uri malformate in path
 * (MethodArgumentTypeMismatchException) si JSON malformat/lipsa
 * (HttpMessageNotReadableException). Toate trebuie sa fie 400 cu corp ApiError.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RequestValidationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private String register(String username) throws Exception {
        String response = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"email\":\"" + username
                                + "@example.com\",\"password\":\"S3cur3P@ss\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("accessToken").asText();
    }

    private String adminToken(String username) {
        Player admin = new Player(username, username + "@example.com", passwordEncoder.encode("S3cur3P@ss"));
        admin.setRole(Player.Role.ADMIN);
        return jwtService.generateToken(playerRepository.save(admin));
    }

    @Test
    void leaderboardLimitBelowMinReturnsBadRequest() throws Exception {
        String token = register("rv_lb_min");
        mockMvc.perform(get("/leaderboard").header("Authorization", "Bearer " + token)
                        .param("limit", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void leaderboardLimitAboveMaxReturnsBadRequest() throws Exception {
        String token = register("rv_lb_max");
        mockMvc.perform(get("/leaderboard").header("Authorization", "Bearer " + token)
                        .param("limit", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void gamesPageSizeAboveMaxReturnsBadRequest() throws Exception {
        String token = register("rv_games_ps");
        mockMvc.perform(get("/games").header("Authorization", "Bearer " + token)
                        .param("pageSize", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void gamesPageBelowMinReturnsBadRequest() throws Exception {
        String token = register("rv_games_page");
        mockMvc.perform(get("/games").header("Authorization", "Bearer " + token)
                        .param("page", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void malformedUuidInPathReturnsBadRequest() throws Exception {
        String token = register("rv_uuid_path");
        mockMvc.perform(get("/players/not-a-uuid/profile").header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void malformedUuidInAdminDeletePathReturnsBadRequest() throws Exception {
        String token = adminToken("rv_uuid_del");
        mockMvc.perform(delete("/players/not-a-uuid").header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void malformedJsonBodyReturnsBadRequest() throws Exception {
        String token = register("rv_bad_json");
        mockMvc.perform(post("/players/me/progress").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void missingBodyReturnsBadRequest() throws Exception {
        String token = register("rv_no_body");
        mockMvc.perform(post("/players/me/progress").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void nonNumericQueryParamReturnsBadRequest() throws Exception {
        String token = register("rv_bad_query");
        mockMvc.perform(get("/leaderboard").header("Authorization", "Bearer " + token)
                        .param("limit", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
}
