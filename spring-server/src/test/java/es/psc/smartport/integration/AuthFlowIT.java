package es.psc.smartport.integration;

import es.psc.smartport.support.IntegrationTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Login y autorización reales de extremo a extremo: un admin crea un supervisor,
 * el supervisor puede crear buques (200) pero no borrarlos (403, solo ADMIN).
 */
class AuthFlowIT extends IntegrationTestSupport {

  @Test
  @DisplayName("admin crea supervisor → el supervisor crea buque (201) pero no borra (403)")
  void loginYAutorizacion() {
    String adminToken = login("admin@psc.es", "admin123");
    String email = "sup" + System.currentTimeMillis() % 100000 + "@psc.es";

    // Admin da de alta un supervisor
    ResponseEntity<String> alta = post("/api/auth/usuarios",
        "{\"email\":\"" + email + "\",\"nombre\":\"Sup Test\",\"password\":\"clave123\",\"rol\":\"SUPERVISOR\"}",
        adminToken);
    assertThat(alta.getStatusCode()).isEqualTo(HttpStatus.CREATED);

    // El nuevo supervisor hace login
    String supToken = login(email, "clave123");
    assertThat(supToken).isNotBlank();

    // Supervisor NO puede borrar (solo ADMIN)
    assertThat(delete("/api/buques/1", supToken).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

    // Supervisor SÍ puede crear buque
    String imo = "IMO" + System.currentTimeMillis() % 1000000;
    ResponseEntity<String> creado = post("/api/buques",
        "{\"nombre\":\"Buque Auth\",\"imo\":\"" + imo + "\"}", supToken);
    assertThat(creado.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(json(creado.getBody()).get("nombre").asText()).isEqualTo("Buque Auth");
  }

  @Test
  @DisplayName("login con contraseña incorrecta → 401 con mensaje genérico")
  void loginIncorrecto_401() {
    ResponseEntity<String> resp = post("/api/auth/login",
        "{\"email\":\"admin@psc.es\",\"password\":\"mala\"}", null);
    assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    assertThat(json(resp.getBody()).get("error").asText()).isEqualTo("Credenciales incorrectas");
  }
}
