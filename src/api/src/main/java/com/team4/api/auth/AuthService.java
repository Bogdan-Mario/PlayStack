package com.team4.api.auth;

import com.team4.api.auth.dto.AuthResponse;
import com.team4.api.auth.dto.ChangePasswordRequest;
import com.team4.api.auth.dto.LoginRequest;
import com.team4.api.auth.dto.RegisterRequest;
import com.team4.api.common.ApiException;
import com.team4.api.model.Player;
import com.team4.api.player.PlayerRepository;
import com.team4.api.player.dto.PlayerProfileResponse;
import com.team4.api.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final PlayerRepository playerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(PlayerRepository playerRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.playerRepository = playerRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /** Inregistreaza un jucator nou si il autentifica imediat (returneaza un token). */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (playerRepository.existsByUsername(request.username())) {
            throw ApiException.conflict("USERNAME_TAKEN", "This username is already in use.");
        }
        if (playerRepository.existsByEmail(request.email())) {
            throw ApiException.conflict("EMAIL_TAKEN", "This email is already in use.");
        }
        Player player = new Player(request.username(), request.email(),
                passwordEncoder.encode(request.password()));
        Player saved = playerRepository.save(player);
        return buildAuthResponse(saved);
    }

    /** Verifica credentialele si emite un token. Mesaj generic ca sa nu dezvaluie ce camp e gresit. */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Player player = playerRepository.findByUsername(request.username())
                .filter(p -> passwordEncoder.matches(request.password(), p.getPasswordHash()))
                .orElseThrow(() -> ApiException.unauthorized("INVALID_CREDENTIALS",
                        "Invalid username or password."));
        return buildAuthResponse(player);
    }

    @Transactional
    public void changePassword(String username, ChangePasswordRequest request) {
        Player player = playerRepository.findByUsername(username)
                .orElseThrow(() -> ApiException.notFound("PLAYER_NOT_FOUND", "Player not found."));
        if (!passwordEncoder.matches(request.currentPassword(), player.getPasswordHash())) {
            // 400, nu 401: apelantul e deja autentificat (token valid) - doar campul
            // currentPassword din body e gresit. Un 401 ar parea ca token-ul a expirat
            // si ar declansa logout pe clienti.
            throw ApiException.badRequest("INCORRECT_PASSWORD", "Current password is incorrect.");
        }
        player.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        playerRepository.save(player);
    }

    private AuthResponse buildAuthResponse(Player player) {
        String token = jwtService.generateToken(player);
        return new AuthResponse(token, "Bearer", jwtService.getExpiresInSeconds(),
                PlayerProfileResponse.from(player));
    }
}
