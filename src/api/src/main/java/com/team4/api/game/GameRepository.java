package com.team4.api.game;

import com.team4.api.model.Game;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface GameRepository extends JpaRepository<Game, UUID> {
    boolean existsByName(String name);
    Optional<Game> findByName(String name);
    Page<Game> findByCategory(String category, Pageable pageable);
}
