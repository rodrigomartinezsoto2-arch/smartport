package es.psc.smartport.repository;

import es.psc.smartport.model.Buque;
import es.psc.smartport.model.EstadoJornada;
import es.psc.smartport.model.FranjaHoraria;
import es.psc.smartport.model.Jornada;
import es.psc.smartport.support.AbstractRepositoryTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * La marca {@code manos_fijadas} distingue las manos declaradas por una persona de las
 * heredadas de la plantilla, y es lo que impide que un cambio de plan pise un dato real.
 */
class ManosFijadasTest extends AbstractRepositoryTest {

  @Autowired private TestEntityManager em;
  @Autowired private JornadaRepository jornadas;

  private Buque buque() {
    Buque b = new Buque();
    b.setNombre("MF-" + System.nanoTime());
    b.setTipoCarga("Clinker");
    em.persist(b);
    return b;
  }

  @Test
  @DisplayName("por defecto las manos NO están fijadas: vienen del plan")
  void porDefectoNoFijadas() {
    Buque b = buque();
    Jornada j = new Jornada();
    j.setBuque(b);
    j.setNumero(1);
    j.setFecha(LocalDate.now());
    j.setFranjaHoraria(FranjaHoraria.MANANA);
    j.setPalas(2);
    em.persist(j);
    em.flush();
    em.clear();

    assertThat(jornadas.findById(j.getId()).orElseThrow().isManosFijadas()).isFalse();
  }

  @Test
  @DisplayName("la marca sobrevive al viaje a la BD")
  void marcaPersiste() {
    Buque b = buque();
    Jornada j = new Jornada();
    j.setBuque(b);
    j.setNumero(1);
    j.setFecha(LocalDate.now());
    j.setFranjaHoraria(FranjaHoraria.TARDE);
    j.setPalas(4);
    j.setGruas(1);
    j.setManosFijadas(true);
    em.persist(j);
    em.flush();
    em.clear();

    Jornada leida = jornadas.findById(j.getId()).orElseThrow();
    assertThat(leida.isManosFijadas()).isTrue();
    assertThat(leida.getPalas()).isEqualTo(4);
    assertThat(leida.getGruas()).isEqualTo(1);
  }

  @Test
  @DisplayName("las jornadas cerradas quedan marcadas: sus manos midieron el cumplimiento")
  void cerradaSeMarca() {
    Buque b = buque();
    Jornada j = new Jornada();
    j.setBuque(b);
    j.setNumero(1);
    j.setFecha(LocalDate.now());
    j.setFranjaHoraria(FranjaHoraria.NOCHE);
    j.setPalas(3);
    j.setObjetivoT(2000.0);
    j.setRealT(1800.0);
    j.setEstado(EstadoJornada.CERRADA);
    j.setCerradaEn(OffsetDateTime.now());
    j.setManosFijadas(true);
    em.persist(j);
    em.flush();
    em.clear();

    Jornada leida = jornadas.findById(j.getId()).orElseThrow();
    assertThat(leida.isManosFijadas()).isTrue();
    // El cumplimiento se mide contra el objetivo congelado con esas manos.
    assertThat(leida.cumplimientoPct()).isEqualTo(90.0);
  }
}
