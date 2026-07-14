package es.psc.smartport.integration;

import com.fasterxml.jackson.databind.JsonNode;
import es.psc.smartport.scheduler.AlarmWorker;
import es.psc.smartport.support.IntegrationTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifica que la migración de datos V2__seed.sql se aplica y es usable:
 * los usuarios demo pueden hacer login, los buques semilla están, y el stock
 * por debajo del mínimo que define el seed hace que el AlarmWorker genere
 * alarmas STOCK_MINIMO.
 */
class SeedFlywayIT extends IntegrationTestSupport {

  @Autowired private AlarmWorker worker;

  @Test
  @DisplayName("usuario demo admin@psc.es puede hacer login (hash BCrypt del seed)")
  void seedAdminHaceLogin() {
    assertThat(login("admin@psc.es", "admin123")).isNotBlank();
  }

  @Test
  @DisplayName("los buques del seed están disponibles vía API")
  void seedBuquesPresentes() {
    String token = login("admin@psc.es", "admin123");
    JsonNode buques = json(get("/api/buques", token).getBody());

    boolean caboPenas = false;
    for (JsonNode b : buques) {
      if ("Cabo Peñas".equals(b.path("nombre").asText())) {
        caboPenas = true;
      }
    }
    assertThat(caboPenas).as("El buque semilla 'Cabo Peñas' debe existir").isTrue();
  }

  @Test
  @DisplayName("el stock bajo mínimo del seed provoca alarmas STOCK_MINIMO al correr el worker")
  void seedProvocaAlarmaStock() {
    String token = login("admin@psc.es", "admin123");
    worker.run();

    JsonNode alarmas = json(get("/api/alarmas", token).getBody());
    boolean hayStockMinimo = false;
    for (JsonNode a : alarmas) {
      if ("STOCK_MINIMO".equals(a.path("tipo").asText())) {
        hayStockMinimo = true;
      }
    }
    assertThat(hayStockMinimo).as("El seed tiene stock por debajo del mínimo").isTrue();
  }
}
