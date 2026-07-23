package com.team4.api.player;

import com.team4.api.model.Player;
import com.team4.api.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Acopera PATCH /players/{id}/role - schimbarea rolului unui jucator,
 * operatiune de administrare rezervata rolului ADMIN. Verifica promovarea la
 * DEVELOPER (inclusiv ca rolul nou da dreptul de a crea jocuri dupa re-login),
 * autorizarea pe roluri si erorile (rol invalid, jucator necunoscut).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RolePromotionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PlayerRepository playerRepository;

    private Player savePlayer(String username, Player.Role role) {
        Player player = new Player(username, username + "@example.com", passwordEncoder.encode("S3cur3P@ss"));
        player.setRole(role);
        return playerRepository.save(player);
    }

    @Test
    void adminCanPromotePlayerToDeveloper() throws Exception {
        Player admin = savePlayer("role_admin", Player.Role.ADMIN);
        Player target = savePlayer("role_target", Player.Role.PLAYER);
        String adminToken = jwtService.generateToken(admin);

        mockMvc.perform(patch("/players/" + target.getId() + "/role")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"DEVELOPER\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(target.getId().toString()))
                .andExpect(jsonPath("$.username").value("role_target"))
                .andExpect(jsonPath("$.role").value("DEVELOPER"));

        assertEquals(Player.Role.DEVELOPER, playerRepository.findById(target.getId()).orElseThrow().getRole());
    }

    @Test
    void promotedPlayerCanCreateGamesAfterRefreshingToken() throws Exception {
        Player admin = savePlayer("role2_admin", Player.Role.ADMIN);
        Player target = savePlayer("role2_target", Player.Role.PLAYER);
        String adminToken = jwtService.generateToken(admin);

        mockMvc.perform(patch("/players/" + target.getId() + "/role")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"DEVELOPER\"}"))
                .andExpect(status().isOk());

        // Rolul e in token; ia efect la urmatorul token emis (re-login), simulat aici.
        Player promoted = playerRepository.findById(target.getId()).orElseThrow();
        String newToken = jwtService.generateToken(promoted);

        mockMvc.perform(post("/games")
                        .header("Authorization", "Bearer " + newToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Promoted Dev Game\",\"activeVersion\":\"1.0.0\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void regularPlayerCannotChangeRole() throws Exception {
        Player player = savePlayer("role3_player", Player.Role.PLAYER);
        Player target = savePlayer("role3_target", Player.Role.PLAYER);
        String playerToken = jwtService.generateToken(player);

        mockMvc.perform(patch("/players/" + target.getId() + "/role")
                        .header("Authorization", "Bearer " + playerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"DEVELOPER\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        assertEquals(Player.Role.PLAYER, playerRepository.findById(target.getId()).orElseThrow().getRole());
    }

    @Test
    void invalidRoleReturnsBadRequest() throws Exception {
        Player admin = savePlayer("role4_admin", Player.Role.ADMIN);
        Player target = savePlayer("role4_target", Player.Role.PLAYER);
        String adminToken = jwtService.generateToken(admin);

        mockMvc.perform(patch("/players/" + target.getId() + "/role")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"WIZARD\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_ROLE"));
    }

    @Test
    void changingRoleOfUnknownPlayerReturnsNotFound() throws Exception {
        Player admin = savePlayer("role5_admin", Player.Role.ADMIN);
        String adminToken = jwtService.generateToken(admin);

        mockMvc.perform(patch("/players/00000000-0000-0000-0000-000000000000/role")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"DEVELOPER\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"));
    }

    @Test
    void changingRoleWithoutTokenIsUnauthorized() throws Exception {
        Player target = savePlayer("role6_target", Player.Role.PLAYER);

        mockMvc.perform(patch("/players/" + target.getId() + "/role")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"DEVELOPER\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void roleParsingIsCaseInsensitive() throws Exception {
        Player admin = savePlayer("role7_admin", Player.Role.ADMIN);
        Player target = savePlayer("role7_target", Player.Role.PLAYER);
        String adminToken = jwtService.generateToken(admin);

        mockMvc.perform(patch("/players/" + target.getId() + "/role")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"developer\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("DEVELOPER"));

        assertEquals(Player.Role.DEVELOPER, playerRepository.findById(target.getId()).orElseThrow().getRole());
    }

    @Test
    void roleParsingTrimsSurroundingWhitespace() throws Exception {
        Player admin = savePlayer("role8_admin", Player.Role.ADMIN);
        Player target = savePlayer("role8_target", Player.Role.PLAYER);
        String adminToken = jwtService.generateToken(admin);

        mockMvc.perform(patch("/players/" + target.getId() + "/role")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"  ADMIN  \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void adminCanDemoteDeveloperBackToPlayer() throws Exception {
        Player admin = savePlayer("role9_admin", Player.Role.ADMIN);
        Player target = savePlayer("role9_target", Player.Role.DEVELOPER);
        String adminToken = jwtService.generateToken(admin);

        mockMvc.perform(patch("/players/" + target.getId() + "/role")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"PLAYER\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("PLAYER"));

        assertEquals(Player.Role.PLAYER, playerRepository.findById(target.getId()).orElseThrow().getRole());
    }

    @Test
    void blankRoleReturnsValidationError() throws Exception {
        Player admin = savePlayer("role10_admin", Player.Role.ADMIN);
        Player target = savePlayer("role10_target", Player.Role.PLAYER);
        String adminToken = jwtService.generateToken(admin);

        mockMvc.perform(patch("/players/" + target.getId() + "/role")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void missingRoleFieldReturnsValidationError() throws Exception {
        Player admin = savePlayer("role11_admin", Player.Role.ADMIN);
        Player target = savePlayer("role11_target", Player.Role.PLAYER);
        String adminToken = jwtService.generateToken(admin);

        mockMvc.perform(patch("/players/" + target.getId() + "/role")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void adminCanPromoteAnotherPlayerToAdmin() throws Exception {
        Player admin = savePlayer("role12_admin", Player.Role.ADMIN);
        Player target = savePlayer("role12_target", Player.Role.PLAYER);
        String adminToken = jwtService.generateToken(admin);

        mockMvc.perform(patch("/players/" + target.getId() + "/role")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }
}
