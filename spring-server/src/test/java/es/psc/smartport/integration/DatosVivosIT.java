package es.psc.smartport.integration;

import com.fasterxml.jackson.databind.JsonNode;
import es.psc.smartport.model.Alarma;
import es.psc.smartport.model.Buque;
import es.psc.smartport.model.DescargaJornada;
import es.psc.smartport.model.SeveridadAlarma;
import es.psc.smartport.model.TipoAlarma;
import es.psc.smartport.repository.AlarmaRepository;
import es.psc.smartport.repository.BuqueRepository;
import es.psc.smartport.repository.DescargaJornadaRepository;
import es.psc.smartport.repository.EstanciaRepository;
import es.psc.smartport.support.IntegrationTestSupport;
import es.psc.smartport.support.TestDataFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Garantiza que la API sirve SIEMPRE el estado actual de la BD (sin caché rancia):
 * GET → modificar por repositorio → GET refleja el cambio, sin reiniciar nada.
 * Cubre los agregados que alimentan el dashboard: resumen de buque, estancias y
 * resumen de alarmas.
 */
class DatosVivosIT extends IntegrationTestSupport {

  @Autowired private BuqueRepository buques;
  @Autowired private DescargaJornadaRepository descargas;
  @Autowired private EstanciaRepository estancias;
  @Autowired private AlarmaRepository alarmas;

  @Test
  @DisplayName("/api/buques/{id}/resumen refleja una descarga añadida por repositorio")
  void resumenReflejaNuevaDescarga() {
    String token = login("admin@psc.es", "admin123");
    Buque b = buques.save(TestDataFactory.buque("Vivo Resumen", "V" + (System.nanoTime() % 1_000_000_000L)));

    // Antes: sin descargas → resumen vacío.
    assertThat(json(get("/api/buques/" + b.getId() + "/resumen", token).getBody())).isEmpty();

    // Cambio directo por repositorio.
    DescargaJornada d = new DescargaJornada();
    d.setBuque(b);
    d.setJornada(1);
    d.setFecha(LocalDate.now());
    d.setObjetivoTon(1000.0);
    d.setRealTon(900.0);
    descargas.save(d);

    // Después: el mismo GET ya lo refleja.
    JsonNode r = json(get("/api/buques/" + b.getId() + "/resumen", token).getBody());
    assertThat(r).hasSize(1);
    assertThat(r.get(0).get("realTon").asDouble()).isEqualTo(900.0);
    assertThat(r.get(0).get("objetivoTon").asDouble()).isEqualTo(1000.0);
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
