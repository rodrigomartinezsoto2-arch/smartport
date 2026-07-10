package es.psc.smartport.dto;

/** Respuesta de POST /api/auth/login: {token, user:{...}} igual que el backend Node. */
public record LoginResponse(
    String token,
    UsuarioResponse user
) {}
