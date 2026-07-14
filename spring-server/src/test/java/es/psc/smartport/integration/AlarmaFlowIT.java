package es.psc.smartport.integration;

import es.psc.smartport.model.Alarma;
import es.psc.smartport.model.SeveridadAlarma;
import es.psc.smartport.repository.AlarmaRepository;
import es.psc.smartport.scheduler.AlarmWorker;
import es.psc.smartport.support.IntegrationTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Ciclo de vida de la alarma de camión con el AlarmWorker invocado a mano:
 * MEDIA → (misma alarma) ALTA → resuelta al cerrar la estancia. El scheduler
 * está desactivado en tests, así que controlamos cada ejecución.
 */
class AlarmaFlowIT extends IntegrationTestSupport {

  @Autowired private AlarmWorker worker;
  @Autowired private AlarmaRepository alarmas;
  @Autowired private JdbcTemplate jdbc;

  @Test
  @DisplayName("estancia demorada: worker crea MEDIA, escala a ALTA (misma alarma) y se resuelve al cerrar")
  void cicloDeVidaAlarmaCamion() {
    String token = login("operario@psc.es", "operario123");

    long id = json(post("/api/estancias",
        "{\"matricula\":\"ALM" + System.currentTimeMillis() % 100000 + "\",\"material\":\"Cereal\"}", token)
        .getBody()).get("id").asLong();
    String clave = "TRK-" + id;

    // 15 min en terminal → MEDIA
    backdateEntrada(id, 15);
    worker.run();
    Alarma media = alarmas.findByClave(clave).orElseThrow();
    assertThat(media.getSeveridad()).isEqualTo(SeveridadAlarma.MEDIA);
    assertThat(media.getResuelta()).isFalse();
    Long alarmaId = media.getId();
    assertThat(clavesActivas(token)).contains(clave);

    // 25 min → escala a ALTA, MISMA alarma (mismo id)
    backdateEntrada(id, 25);
    worker.run();
    Alarma alta = alarmas.findByClave(clave).orElseThrow();
    assertThat(alta.getId()).isEqualTo(alarmaId);
    assertThat(alta.getSeveridad()).isEqualTo(SeveridadAlarma.ALTA);

    // Cerrar la estancia → alarma resuelta
    patch("/api/estancias/" + id, "{\"estado\":\"FINALIZADO\",\"salidaEn\":\"now\"}", token);
    assertThat(alarmas.findByClave(clave).orElseThrow().getResuelta()).isTrue();

    // Nueva ejecución del worker: sigue resuelta (la estancia ya no está activa)
    worker.run();
    assertThat(alarmas.findByClave(clave).orElseThrow().getResuelta()).isTrue();
    assertThat(clavesActivas(token)).doesNotContain(clave);
  }

  private void backdateEntrada(long estanciaId, int minutos) {
    jdbc.update("UPDATE estancia SET entrada_en = ? WHERE id = ?",
        OffsetDateTime.now().minusMinutes(minutos), estanciaId);
  }

  private java.util.List<String> clavesActivas(String token) {
    java.util.List<String> claves = new java.util.ArrayList<>();
    json(get("/api/alarmas", token).getBody())
        .forEach(a -> claves.add(a.path("clave").asText()));
    return claves;
  }
}
