package es.psc.smartport.dto;

import jakarta.validation.constraints.NotBlank;

/** Cuerpo de POST /api/auth/login */
public record LoginRequest(
    @NotBlank(message = "Email requerido") String email,
    @NotBlank(message = "Contraseña requerida") String password
) {}
