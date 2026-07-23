package com.team4.api.auth;

import com.team4.api.game.GameRepository;
import com.team4.api.model.Game;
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
 * Seedeaza conturile si jocul de test folosite de suita QA (qa_testuser,
 * qa_testuser2, "QA Test Game"), astfel incat testele de gifts/leaderboard
 * sa aiba mereu doi jucatori si un gameId valid disponibile.
 * Idempotent: nu recreeaza/suprascrie conturile/jocul daca exista deja.
 * Parolele vin din env vars (vezi .env.example), nu sunt hard-codate.
 */
@Configuration
public class QaUserSeeder {

    private static final Logger log = LoggerFactory.getLogger(QaUserSeeder.class);
    private static final String QA_GAME_NAME = "QA Test Game";
    private static final long QA_STARTING_COINS = 1000L;

    @Bean
    public CommandLineRunner seedQaUsers(PlayerRepository playerRepository,
                                         GameRepository gameRepository,
                                         PasswordEncoder passwordEncoder,
                                         @Value("${qa.seed.enabled:false}") boolean enabled,
                                         @Value("${qa.seed.testuser1-password:}") String password1,
                                         @Value("${qa.seed.testuser2-password:}") String password2) {
        return args -> {
            if (!enabled) {
                return;
            }
            seedIfMissing(playerRepository, passwordEncoder, "qa_testuser",
                    "qa_testuser@example.com", password1);
            seedIfMissing(playerRepository, passwordEncoder, "qa_testuser2",
                    "qa_testuser2@example.com", password2);
            seedGameIfMissing(gameRepository);
        };
    }

    private void seedGameIfMissing(GameRepository gameRepository) {
        if (gameRepository.existsByName(QA_GAME_NAME)) {
            return;
        }
        Game game = gameRepository.save(new Game(QA_GAME_NAME, "1.0.0"));
        log.info("Seeded QA game: {} (id={}) - fetch its id via GET /games", QA_GAME_NAME, game.getId());
    }

    private void seedIfMissing(PlayerRepository playerRepository, PasswordEncoder passwordEncoder,
                               String username, String email, String password) {
        if (playerRepository.existsByUsername(username)) {
            return;
        }
        if (password == null || password.isBlank()) {
            log.warn("Skipping QA seed for {}: no password configured "
                    + "(set qa.seed.{}-password / the matching env var).", username, username);
            return;
        }
        Player player = new Player(username, email, passwordEncoder.encode(password));
        player.addCoins(QA_STARTING_COINS);
        playerRepository.save(player);
        log.info("Seeded QA account: {} (coins={})", username, QA_STARTING_COINS);
    }
}
