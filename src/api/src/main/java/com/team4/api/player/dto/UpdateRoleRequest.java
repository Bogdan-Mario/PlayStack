package com.team4.api.player.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Cererea de schimbare a rolului unui jucator (folosita de ADMIN).
 * `role` e un String (nu enum direct) ca o valoare invalida sa produca un
 * 400 INVALID_ROLE consistent in serviciu, nu o eroare de parsare JSON.
 */
public record UpdateRoleRequest(
        @NotBlank String role) {
}
