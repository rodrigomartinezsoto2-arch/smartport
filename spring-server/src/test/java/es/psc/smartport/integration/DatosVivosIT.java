package es.psc.smartport.integration;

import com.fasterxml.jackson.databind.JsonNode;
import es.psc.smartport.model.Alarma;
import es.psc.smartport.model.Buque;
import es.psc.smartport.model.EstadoJornada;
import es.psc.smartport.model.FranjaHoraria;
import es.psc.smartport.model.Jornada;
import es.psc.smartport.model.SeveridadAlarma;
import es.psc.smartport.model.TipoAlarma;
import es.psc.smartport.repository.AlarmaRepository;
import es.psc.smartport.repository.BuqueRepository;
import es.psc.smartport.repository.EstanciaRepository;
import es.psc.smartport.repository.JornadaRepository;
import es.psc.smartport.support.IntegrationTestSupport;
import es.psc.smartport.support.TestDataFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Garantiza que la API sirve SIEMPRE el estado actual de la BD (sin caché rancia):
 * GET → modificar por repositorio → GET refleja el cambio, sin reiniciar nada.
 * Cubre los agregados que alimentan el dashboard: jornadas de un buque, estancias y
 * resumen de alarmas.
 */
class DatosVivosIT extends IntegrationTestSupport {

  @Autowired private BuqueRepository buques;
  @Autowired private JornadaRepository jornadas;
  @Autowired private EstanciaRepository estancias;
  @Autowired private AlarmaRepository alarmas;

  @Test
  @DisplayName("/api/buques/{id}/jornadas refleja una jornada añadida por repositorio")
  void jornadasReflejaNuevaDescarga() {
    String token = login("admin@psc.es", "admin123");
    Buque b = buques.save(TestDataFactory.buque("Vivo Jornadas", "V" + (System.nanoTime() % 1_000_000_000L)));

    // Antes: sin jornadas → lista vacía.
    assertThat(json(get("/api/buques/" + b.getId() + "/jornadas", token).getBody())).isEmpty();

    // Cambio directo por repositorio.
    Jornada j = new Jornada();
    j.setBuque(b);
    j.setNumero(1);
    j.setFranjaHoraria(FranjaHoraria.MANANA);
    j.setFecha(LocalDate.now());
    j.setObjetivoT(1000.0);
    j.setRealT(900.0);
    j.setEstado(EstadoJornada.CERRADA);
    j.setCerradaEn(OffsetDateTime.now());
    jornadas.save(j);

    // Después: el mismo GET ya lo refleja.
    JsonNode r = json(get("/api/buques/" + b.getId() + "/jornadas", token).getBody());
    assertThat(r).hasSize(1);
    assertThat(r.get(0).get("realT").asDouble()).isEqualTo(900.0);
    assertThat(r.get(0).get("objetivoT").asDouble()).isEqualTo(1000.0);
    assertThat(r.get(0).get("estado").asText()).isEqualTo("CERRADA");
  }

  @Test
  @DisplayName("/api/estancias refleja una estancia añadida por repositorio")
  void estanciasReflejaNueva() {
    String token = login("admin@psc.es", "admin123");
    int antes = json(get("/api/estancias?todas=true", token).getBody()).size();

    estancias.save(TestDataFactory.estanciaActiva("VIVO" + System.nanoTime() % 100000, null, null));

    int despues = json(get("/api/estancias?todas=true", token).getBody()).size();
    assertThat(despues).isEqualTo(antes + 1);
  }

  @Test
  @DisplayName("/api/alarmas/resumen refleja una alarma activa añadida por repositorio")
  void alarmasResumenReflejaNueva() {
    String token = login("admin@psc.es", "admin123");
    long antes = json(get("/api/alarmas/resumen", token).getBody()).get("total").asLong();

    Alarma a = new Alarma();
    a.setClave("VIVO-" + System.nanoTime());
    a.setTipo(TipoAlarma.SISTEMA);
    a.setSeveridad(SeveridadAlarma.ALTA);
    a.setTitulo("Alarma viva");
    a.setResuelta(false);
    alarmas.save(a);

    long despues = json(get("/api/alarmas/resumen", token).getBody()).get("total").asLong();
    assertThat(despues).isEqualTo(antes + 1);
  }
}
