package es.psc.smartport.service;

import es.psc.smartport.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/**
 * Generación y verificación de JWT (HS256), equivalente al backend Node.
 * El payload lleva {sub=email, id, nombre, rol} y expira según smartport.jwt.expiration-ms.
 */
@Service
public class JwtService {

  private final SecretKey key;
  private final long expirationMs;

  public JwtService(
      @Value("${smartport.jwt.secret}") String secret,
      @Value("${smartport.jwt.expiration-ms}") long expirationMs) {
    this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    this.expirationMs = expirationMs;
  }

  public String generar(Usuario u) {
    Instant now = Instant.now();
    return Jwts.builder()
        .subject(u.getEmail())
        .claim("id", u.getId())
        .claim("nombre", u.getNombre())
        .claim("rol", u.getRol().name())
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plusMillis(expirationMs)))
        .signWith(key)
        .compact();
  }

  /** Devuelve los claims si el token es válido; lanza JwtException si no lo es. */
  public Claims parse(String token) {
    return Jwts.parser()
        .verifyWith(key)
        .build()
        .parseSignedClaims(token)
        .getPayload();
  }
}
