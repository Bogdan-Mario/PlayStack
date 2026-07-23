package com.team4.api.ping;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Entitate minimala folosita doar pentru a verifica conexiunea la baza de date.
 * Hibernate va crea tabela `ping` automat (ddl-auto=update).
 */
@Entity
@Table(name = "ping")
public class PingEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Instant createdAt;

    protected PingEntity() {
        // necesar pentru JPA
    }

    public PingEntity(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
