package es.psc.smartport.service;

import es.psc.smartport.model.Rol;
import es.psc.smartport.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Tests unitarios del {@link JwtService} (generación/verificación HS256, sin Spring). */
class JwtServiceTest {

  private static final String SECRET = "test_secret_test_secret_test_secret_32b";

  private Usuario usuario() {
    Usuario u = new Usuario();
    u.setId(42L);
    u.setEmail("admin@psc.es");
    u.setNombre("Admin Demo");
    u.setRol(Rol.ADMIN);
    return u;
  }

  @Test
  @DisplayName("generar + parse: el payload lleva sub=email, id, nombre y rol")
  void generarYParse_llevaClaims() {
    JwtService jwt = new JwtService(SECRET, 3_600_000);

    String token = jwt.generar(usuario());
    Claims claims = jwt.parse(token);

    assertThat(claims.getSubject()).isEqualTo("admin@psc.es");
    assertThat(claims.get("id", Number.class).longValue()).isEqualTo(42L);
    assertThat(claims.get("nombre", String.class)).isEqualTo("Admin Demo");
    assertThat(claims.get("rol", String.class)).isEqualTo("ADMIN");
  }

  @Test
  @DisplayName("token expirado → parse lanza JwtException")
  void tokenExpirado_esInvalido() {
    JwtService jwt = new JwtService(SECRET, -1_000); // ya expirado al generarse
    String token = jwt.generar(usuario());

    assertThatThrownBy(() -> jwt.parse(token)).isInstanceOf(JwtException.class);
  }

  @Test
  @DisplayName("token manipulado → parse lanza JwtException (firma inválida)")
  void tokenManipulado_esInvalido() {
    JwtService jwt = new JwtService(SECRET, 3_600_000);
    String token = jwt.generar(usuario());
    String manipulado = token.substring(0, token.length() - 3) + "xyz";

    assertThatThrownBy(() -> jwt.parse(manipulado)).isInstanceOf(JwtException.class);
  }

  @Test
  @DisplayName("token firmado con otro secreto → parse lanza JwtException")
  void tokenOtroSecreto_esInvalido() {
    String token = new JwtService(SECRET, 3_600_000).generar(usuario());
    JwtService otro = new JwtService("otro_secreto_otro_secreto_otro_secreto_32", 3_600_000);

    assertThatThrownBy(() -> otro.parse(token)).isInstanceOf(JwtException.class);
  }
}
