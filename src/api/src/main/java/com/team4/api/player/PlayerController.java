package com.team4.api.player;

import com.team4.api.auth.AuthService;
import com.team4.api.auth.dto.ChangePasswordRequest;
import com.team4.api.player.dto.AddCoinsRequest;
import com.team4.api.player.dto.AddProgressRequest;
import com.team4.api.player.dto.PlayerProfileResponse;
import com.team4.api.player.dto.PlayerRoleResponse;
import com.team4.api.player.dto.UpdateProfileRequest;
import com.team4.api.player.dto.UpdateRoleRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/players")
public class PlayerController {

    private final PlayerService playerService;
    private final AuthService authService;

    public PlayerController(PlayerService playerService, AuthService authService) {
        this.playerService = playerService;
        this.authService = authService;
    }

    /** Profilul jucatorului autentificat (din token). */
    @GetMapping("/me")
    public PlayerProfileResponse getCurrentPlayer(Authentication authentication) {
        return playerService.getProfileByUsername(authentication.getName());
    }

    /** Actualizeaza profilul propriu (display name, avatar). */
    @PatchMapping("/me")
    public PlayerProfileResponse updateProfile(Authentication authentication,
                                               @Valid @RequestBody UpdateProfileRequest request) {
        return playerService.updateProfile(authentication.getName(), request);
    }

    /** Acumuleaza progres (XP) pentru jucatorul autentificat. */
    @PostMapping("/me/progress")
    public PlayerProfileResponse addProgress(Authentication authentication,
                                             @Valid @RequestBody AddProgressRequest request) {
        return playerService.addProgress(authentication.getName(), request);
    }

    /** Profilul public al unui jucator dupa id. */
    @GetMapping("/{id}/profile")
    public PlayerProfileResponse getPlayerProfile(@PathVariable UUID id) {
        return playerService.getProfileById(id);
    }

    /** Actualizeaza profilul unui jucator dupa id (doar propriul profil). */
    @PatchMapping("/{id}/profile")
    public PlayerProfileResponse updatePlayerProfile(@PathVariable UUID id,
                                                      Authentication authentication,
                                                      @Valid @RequestBody UpdateProfileRequest request) {
        return playerService.updateProfileById(id, authentication.getName(), request);
    }

    /** Adauga monede la soldul unui jucator dupa id (doar propriul sold). */
    @PostMapping("/{id}/coins")
    public PlayerProfileResponse addCoins(@PathVariable UUID id,
                                          Authentication authentication,
                                          @Valid @RequestBody AddCoinsRequest request) {
        return playerService.addCoinsById(id, authentication.getName(), request);
    }

    /** Schimbarea parolei contului propriu. */
    @PatchMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(Authentication authentication,
                               @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(authentication.getName(), request);
    }

    /**
     * Schimba rolul unui jucator (ex: promovare la DEVELOPER). Operatiune de
     * administrare, rezervata rolului ADMIN (impus in SecurityConfig).
     */
    @PatchMapping("/{id}/role")
    public PlayerRoleResponse updateRole(@PathVariable UUID id,
                                         @Valid @RequestBody UpdateRoleRequest request) {
        return playerService.updateRole(id, request);
    }

    /**
     * Sterge un cont de pe platforma. Operatiune de administrare, rezervata
     * rolului ADMIN (impus in SecurityConfig). Hard delete cu cleanup al
     * datelor dependente. Necunoscut -> 404 PLAYER_NOT_FOUND.
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePlayer(@PathVariable UUID id) {
        playerService.deletePlayer(id);
    }
}
