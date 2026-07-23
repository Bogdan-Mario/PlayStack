package com.team4.api.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.team4.api.model.Player;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Emite si valideaza token-uri JWT (HMAC-SHA256) folosind Auth0 java-jwt.
 * Secretul si durata de viata vin din configurare (app.jwt.*).
 */
@Service
public class JwtService {

    private final Algorithm algorithm;
    private final long expirationMs;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiration-ms}") long expirationMs) {
        this.algorithm = Algorithm.HMAC256(secret);
        this.expirationMs = expirationMs;
    }

    /** Genereaza un token avand subiectul = username si claim-urile `pid` (id) si `role`. */
    public String generateToken(Player player) {
        Instant now = Instant.now();
        return JWT.create()
                .withSubject(player.getUsername())
                .withClaim("pid", player.getId().toString())
                .withClaim("role", player.getRole().name())
                .withIssuedAt(now)
                .withExpiresAt(now.plusMillis(expirationMs))
                .sign(algorithm);
    }

    /** Verifica semnatura + expirarea si returneaza username-ul (subiectul). Arunca la token invalid. */
    public String validateAndGetUsername(String token) {
        return decode(token).getSubject();
    }

    /** Verifica semnatura + expirarea si returneaza rolul (claim `role`). Implicit PLAYER pentru token-uri vechi. */
    public String validateAndGetRole(String token) {
        String role = decode(token).getClaim("role").asString();
        return role != null ? role : Player.Role.PLAYER.name();
    }

    private DecodedJWT decode(String token) {
        return JWT.require(algorithm).build().verify(token);
    }

    public long getExpiresInSeconds() {
        return expirationMs / 1000;
    }
}
