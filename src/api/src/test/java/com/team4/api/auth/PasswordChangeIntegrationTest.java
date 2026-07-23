package com.team4.api.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifica codurile de status pentru PATCH /players/me/password. In special
 * confirma ca o parola curenta gresita -> 400 (nu 401): apelantul e autentificat,
 * doar campul din body e gresit.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PasswordChangeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String token;

    @BeforeEach
    void registerPlayer() throws Exception {
        String response = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"pw_user","email":"pw_user@example.com","password":"S3cur3P@ss"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        token = objectMapper.readTree(response).get("accessToken").asText();
    }

    @Test
    void wrongCurrentPasswordReturnsBadRequestNotUnauthorized() throws Exception {
        mockMvc.perform(patch("/players/me/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"wrong-password","newPassword":"N3wP@ssword"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INCORRECT_PASSWORD"));
    }

    @Test
    void successfulChangeReturnsNoContentAndNewPasswordWorks() throws Exception {
        mockMvc.perform(patch("/players/me/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"S3cur3P@ss","newPassword":"N3wP@ssword"}
                                """))
                .andExpect(status().isNoContent());

        // parola noua functioneaza
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"pw_user","password":"N3wP@ssword"}
                                """))
                .andExpect(status().isOk());

        // parola veche nu mai functioneaza -> 401 INVALID_CREDENTIALS (asta chiar e auth)
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"pw_user","password":"S3cur3P@ss"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void tooShortNewPasswordReturnsValidationError() throws Exception {
        mockMvc.perform(patch("/players/me/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"S3cur3P@ss","newPassword":"short"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void blankCurrentPasswordReturnsValidationError() throws Exception {
        mockMvc.perform(patch("/players/me/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"","newPassword":"N3wP@ssword"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void changingPasswordWithoutTokenIsUnauthorized() throws Exception {
        mockMvc.perform(patch("/players/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"S3cur3P@ss","newPassword":"N3wP@ssword"}
                                """))
                .andExpect(status().isUnauthorized());
    }
}
