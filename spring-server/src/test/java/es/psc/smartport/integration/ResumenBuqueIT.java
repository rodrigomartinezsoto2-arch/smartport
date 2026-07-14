package es.psc.smartport.integration;

import com.fasterxml.jackson.databind.JsonNode;
import es.psc.smartport.support.IntegrationTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Resumen de buque de extremo a extremo: se crean 3 descargas por jornada y
 * GET /api/buques/{id}/resumen devuelve la agregación objetivo vs real.
 */
class ResumenBuqueIT extends IntegrationTestSupport {

  @Test
  @DisplayName("3 descargas por jornada → el resumen agrega objetivo vs real por jornada")
  void resumenAgregaPorJornada() {
    String token = login("supervisor@psc.es", "supervisor123");
    String imo = "RES" + System.currentTimeMillis() % 1000000;

    long buqueId = json(post("/api/buques",
        "{\"nombre\":\"Buque Resumen\",\"imo\":\"" + imo + "\"}", token).getBody())
        .get("id").asLong();

    post("/api/buques/" + buqueId + "/descargas", "{\"jornada\":1,\"objetivoTon\":1000,\"realTon\":900}", token);
    post("/api/buques/" + buqueId + "/descargas", "{\"jornada\":2,\"objetivoTon\":1500,\"realTon\":1580}", token);
    post("/api/buques/" + buqueId + "/descargas", "{\"jornada\":3,\"objetivoTon\":2000,\"realTon\":1900}", token);

    JsonNode resumen = json(get("/api/buques/" + buqueId + "/resumen", token).getBody());
    assertThat(resumen).hasSize(3);

    JsonNode j2 = buscarJornada(resumen, 2);
    assertThat(j2.get("objetivoTon").asDouble()).isEqualTo(1500.0);
    assertThat(j2.get("realTon").asDouble()).isEqualTo(1580.0);
  }

  private JsonNode buscarJornada(JsonNode resumen, int jornada) {
    for (JsonNode fila : resumen) {
      if (fila.get("jornada").asInt() == jornada) {
        return fila;
      }
    }
    throw new AssertionError("No se encontró la jornada " + jornada);
  }
}
