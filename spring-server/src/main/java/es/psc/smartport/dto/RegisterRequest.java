package es.psc.smartport.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Cuerpo de POST /api/auth/usuarios (alta de usuario, solo ADMIN).
 * {@code rol} es opcional: si no llega se asume OPERARIO (igual que el backend Node).
 */
public record RegisterRequest(
    @NotBlank(message = "Email requerido") @Email(message = "Email no válido") String email,
    @NotBlank(message = "Nombre requerido") String nombre,
    @NotBlank(message = "Contraseña requerida") @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres") String password,
    String rol
) {}
