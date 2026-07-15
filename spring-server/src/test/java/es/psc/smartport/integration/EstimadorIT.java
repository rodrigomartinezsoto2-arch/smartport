package es.psc.smartport.integration;

import com.fasterxml.jackson.databind.JsonNode;
import es.psc.smartport.model.Buque;
import es.psc.smartport.model.DescargaJornada;
import es.psc.smartport.model.ManoJornada;
import es.psc.smartport.model.TipoMano;
import es.psc.smartport.repository.BuqueRepository;
import es.psc.smartport.repository.DescargaJornadaRepository;
import es.psc.smartport.repository.ManoJornadaRepository;
import es.psc.smartport.support.IntegrationTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Flujo e2e del estimador: se siembra histórico de un material (ritmo 2.000 t/mano),
 * se crea un buque nuevo del mismo material con manos y descarga pendiente, y
 * GET /api/buques/{id}/resumen devuelve la estimación esperada.
 */
class EstimadorIT extends IntegrationTestSupport {

  @Autowired private BuqueRepository buques;
  @Autowired private DescargaJornadaRepository descargas;
  @Autowired private ManoJornadaRepository manos;

  private Buque buque(String tipoCarga) {
    Buque b = new Buque();
    b.setNombre("EST-" + System.nanoTime());
    b.setTipoCarga(tipoCarga);
    return buques.save(b);
  }

  private void mano(Buque b, int jornada, int cantidad) {
    ManoJornada m = new ManoJornada();
    m.setBuque(b);
    m.setJornada(jornada);
    m.setTipo(TipoMano.PALA);
    m.setCantidad(cantidad);
    manos.save(m);
  }

  private void descarga(Buque b, int jornada, double objetivo, double real) {
    DescargaJornada d = new DescargaJornada();
    d.setBuque(b);
    d.setJornada(jornada);
    d.setFecha(LocalDate.now());
    d.setObjetivoTon(objetivo);
    d.setRealTon(real);
    descargas.save(d);
  }

  @Test
  @DisplayName("histórico sembrado + buque nuevo del mismo material → /resumen devuelve la estimación")
  void resumenDevuelveEstimacion() {
    String material = "EST-MAT-" + System.nanoTime();

    // Histórico: 4.000 t reales con 2 manos → ritmo 2.000 t/mano.
    Buque hist = buque(material);
    mano(hist, 1, 2);
    descarga(hist, 1, 4000, 4000);

    // Buque nuevo del mismo material: 2 manos y 8.000 t pendientes (objetivo 8.000, real 0).
    Buque nuevo = buque(material);
    mano(nuevo, 1, 2);
    descarga(nuevo, 1, 8000, 0);

    String token = login("admin@psc.es", "admin123");
    JsonNode resumen = json(get("/api/buques/" + nuevo.getId() + "/resumen", token).getBody());

    assertThat(resumen).isNotEmpty();
    JsonNode fila = resumen.get(0);
    assertThat(fila.get("base").asText()).isEqualTo("MATERIAL");
    assertThat(fila.get("ritmoPorMano").asDouble()).isEqualTo(2000.0);
    // pendiente 8000 / (2000 × 2) = 2 jornadas ; objetivo sugerido 4000
    assertThat(fila.get("jornadasEstimadas").asInt()).isEqualTo(2);
    assertThat(fila.get("objetivoSugeridoPorJornada").asDouble()).isEqualTo(4000.0);
  }
}
