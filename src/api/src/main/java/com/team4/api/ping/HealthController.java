package com.team4.api.ping;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

/**
 * Endpoint de health-check care chiar atinge baza de date:
 * insereaza un rand in `ping` si returneaza numarul total de inregistrari.
 * Daca raspunsul vine cu status "ok", conexiunea Spring Boot <-> PostgreSQL functioneaza.
 */
@RestController
@RequestMapping("/health")
public class HealthController {

    private final PingRepository pingRepository;

    public HealthController(PingRepository pingRepository) {
        this.pingRepository = pingRepository;
    }

    @GetMapping("/db")
    public Map<String, Object> checkDatabase() {
        PingEntity saved = pingRepository.save(new PingEntity(Instant.now()));
        long total = pingRepository.count();

        return Map.of(
                "status", "ok",
                "database", "postgresql",
                "insertedId", saved.getId(),
                "totalPings", total
        );
    }
}
