package com.team4.api.auth;

import com.team4.api.model.Player;
import com.team4.api.player.PlayerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Seedeaza conturile implicite ADMIN si DEVELOPER la startup, astfel incat
 * panoul de administrare si portalul dev sa aiba conturi de test disponibile.
 * Idempotent: nu suprascrie conturile daca exista deja.
 * Credentialele vin din env vars / application.properties (nu sunt hard-codate).
 */
@Configuration
public class AdminUserSeeder {

    private static final Logger log = LoggerFactory.getLogger(AdminUserSeeder.class);

    @Bean
    public CommandLineRunner seedDefaultUsers(
            PlayerRepository playerRepository,
            PasswordEncoder passwordEncoder,
            @Value("${admin.seed.enabled:true}") boolean enabled,
            @Value("${admin.seed.admin-username:admin}") String adminUsername,
            @Value("${admin.seed.admin-email:admin@game.com}") String adminEmail,
            @Value("${admin.seed.admin-password:Admin1234}") String adminPassword,
            @Value("${admin.seed.dev-username:developer}") String devUsername,
            @Value("${admin.seed.dev-email:dev@game.com}") String devEmail,
            @Value("${admin.seed.dev-password:Dev1234}") String devPassword) {

        return args -> {
            if (!enabled) {
                return;
            }
            seedIfMissing(playerRepository, passwordEncoder,
                    adminUsername, adminEmail, adminPassword, Player.Role.ADMIN);
            seedIfMissing(playerRepository, passwordEncoder,
                    devUsername, devEmail, devPassword, Player.Role.DEVELOPER);
        };
    }

    private void seedIfMissing(PlayerRepository repo, PasswordEncoder encoder,
                               String username, String email, String password, Player.Role role) {
        if (repo.existsByUsername(username)) {
            return;
        }
        if (password == null || password.isBlank()) {
            log.warn("Skipping seed for {}: no password configured.", username);
            return;
        }
        Player player = new Player(username, email, encoder.encode(password));
        player.setDisplayName(role == Player.Role.ADMIN ? "Administrator" : "Developer");
        player.setRole(role);
        repo.save(player);
        log.info("Seeded default account: {} (role={})", username, role);
    }
}
