package es.psc.smartport.integration;

import com.fasterxml.jackson.databind.JsonNode;
import es.psc.smartport.support.IntegrationTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Flujo completo de un camión sobre HTTP real: login → entrada → aparece en
 * activas → salida con destino = almacén existente → finaliza, sale de activas y
 * el stock del almacén se incrementa exactamente con la diferencia de pesadas.
 */
class CamionFlowIT extends IntegrationTestSupport {

  @Test
  @DisplayName("entrada → activas → salida en Almacén A: FINALIZADO y stock +24000")
  void flujoCamionCompleto() {
    String token = login("operario@psc.es", "operario123");
    String matricula = "TST" + System.currentTimeMillis() % 100000;

    double antes = stockAlmacen(token, "Almacén A", "Cereal");

    // Entrada
    ResponseEntity<String> creada = post("/api/estancias",
        "{\"matricula\":\"" + matricula + "\",\"material\":\"Cereal\","
            + "\"almacen\":\"Almacén A\",\"pesoEntrada\":30000}", token);
    assertThat(creada.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    long id = json(creada.getBody()).get("id").asLong();

    // Aparece en activas
    assertThat(matriculasActivas(token)).contains(matricula);

    // Salida con pesada y destino
    ResponseEntity<String> cerrada = patch("/api/estancias/" + id,
        "{\"estado\":\"FINALIZADO\",\"pesoSalida\":6000,\"salidaEn\":\"now\",\"almacen\":\"Almacén A\"}",
        token);
    assertThat(cerrada.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(json(cerrada.getBody()).get("estado").asText()).isEqualTo("FINALIZADO");

    // Ya no está en activas
    assertThat(matriculasActivas(token)).doesNotContain(matricula);

    // Stock incrementado en |30000 - 6000| = 24000
    double despues = stockAlmacen(token, "Almacén A", "Cereal");
    assertThat(despues).isEqualTo(antes + 24000.0);
  }

  private java.util.List<String> matriculasActivas(String token) {
    JsonNode arr = json(get("/api/estancias", token).getBody());
    java.util.List<String> matriculas = new java.util.ArrayList<>();
    arr.forEach(e -> matriculas.add(e.get("matricula").asText()));
    return matriculas;
  }

  private double stockAlmacen(String token, String almacen, String material) {
    JsonNode almacenes = json(get("/api/almacenes", token).getBody());
    for (JsonNode a : almacenes) {
      if (a.get("nombre").asText().equals(almacen)) {
        for (JsonNode s : a.get("stock")) {
          if (material.equals(s.path("material").asText())) {
            return s.get("cantidad").asDouble();
          }
        }
      }
    }
    return 0.0;
  }
}
