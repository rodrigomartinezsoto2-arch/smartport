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
 * Verifica la @Query de agregación {@code ritmoPorMaterial} contra PostgreSQL real:
 * suma bien real_t y manos por material, y excluye lo que no es muestra válida
 * (jornadas sin manos, sin cerrar, o con real 0).
 */
class RitmoPorMaterialQueryTest extends AbstractRepositoryTest {

  @Autowired private TestEntityManager em;
  @Autowired private JornadaRepository jornadas;

  private Buque buque(String tipoCarga) {
    Buque b = new Buque();
    b.setNombre("B-" + tipoCarga + "-" + System.nanoTime());
    b.setTipoCarga(tipoCarga);
    em.persist(b);
    return b;
  }

  /** Jornada cerrada con sus manos. Las manos viven ya en la propia jornada. */
  private void jornada(Buque b, int numero, int palas, int gruas, double real) {
    Jornada j = new Jornada();
    j.setBuque(b);
    j.setNumero(numero);
    j.setFecha(LocalDate.now().plusDays(numero));
    j.setFranjaHoraria(FranjaHoraria.MANANA);
    j.setPalas(palas);
    j.setGruas(gruas);
    j.setObjetivoT(5000.0);
    j.setRealT(real);
    j.setEstado(EstadoJornada.CERRADA);
    j.setCerradaEn(OffsetDateTime.now());
    em.persist(j);
  }

  @Test
  @DisplayName("ritmoPorMaterial suma real y manos por material y excluye jornadas sin manos")
  void ritmoPorMaterial_sumaYExcluyeSinManos() {
    String material = "Clinker-" + System.nanoTime(); // material único para aislar del seed
    Buque a = buque(material);
    Buque b = buque(material);

    // 3 jornadas con manos: real 4000 y 2 manos cada una → sum_real=12000, sum_manos=6.
    jornada(a, 1, 2, 0, 4000);
    jornada(a, 2, 2, 0, 4000);
    jornada(b, 1, 0, 2, 4000);

    // Jornada SIN manos → debe excluirse (no aporta ni real ni manos).
    jornada(a, 3, 0, 0, 9999);

    em.flush();
    em.clear();

    Object[] fila = jornadas.ritmoPorMaterial().stream()
        .filter(f -> material.equals(f[0]))
        .findFirst().orElseThrow();

    double sumReal = ((Number) fila[1]).doubleValue();
    double sumManos = ((Number) fila[2]).doubleValue();
    assertThat(sumReal).isEqualTo(12000.0);   // la jornada sin manos (9999) NO cuenta
    assertThat(sumManos).isEqualTo(6.0);
    assertThat(sumReal / sumManos).isEqualTo(2000.0); // ritmo por mano
  }

  @Test
  @DisplayName("una jornada con real_t = 0 se excluye del ritmo")
  void ritmoPorMaterial_excluyeRealCero() {
    String material = "Cero-" + System.nanoTime();
    Buque a = buque(material);
    jornada(a, 1, 2, 0, 0); // real 0 → excluida

    em.flush();
    em.clear();

    boolean presente = jornadas.ritmoPorMaterial().stream().anyMatch(f -> material.equals(f[0]));
    assertThat(presente).isFalse();
  }

  @Test
  @DisplayName("una jornada sin cerrar no cuenta como histórico")
  void ritmoPorMaterial_excluyeAbiertas() {
    String material = "Abierta-" + System.nanoTime();
    Buque a = buque(material);

    // Planificada con objetivo pero sin cerrar: durante el turno no hay dato real que
    // pueda alimentar ningún ritmo.
    Jornada j = new Jornada();
    j.setBuque(a);
    j.setNumero(1);
    j.setFecha(LocalDate.now());
    j.setFranjaHoraria(FranjaHoraria.MANANA);
    j.setPalas(2);
    j.setObjetivoT(5000.0);
    j.setEstado(EstadoJornada.PLANIFICADA);
    em.persist(j);

    em.flush();
    em.clear();

    boolean presente = jornadas.ritmoPorMaterial().stream().anyMatch(f -> material.equals(f[0]));
    assertThat(presente).isFalse();
  }
}
