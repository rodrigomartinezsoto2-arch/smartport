package es.psc.smartport.repository;

import es.psc.smartport.model.Buque;
import es.psc.smartport.model.DescargaJornada;
import es.psc.smartport.model.ManoJornada;
import es.psc.smartport.model.TipoMano;
import es.psc.smartport.support.AbstractRepositoryTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifica la @Query de agregación {@code ritmoPorMaterial} contra PostgreSQL real:
 * suma bien real_ton y manos por material, y EXCLUYE jornadas sin manos.
 */
class EstimacionQueryTest extends AbstractRepositoryTest {

  @Autowired private TestEntityManager em;
  @Autowired private DescargaJornadaRepository descargas;

  private Buque buque(String tipoCarga) {
    Buque b = new Buque();
    b.setNombre("B-" + tipoCarga + "-" + System.nanoTime());
    b.setTipoCarga(tipoCarga);
    em.persist(b);
    return b;
  }

  private void mano(Buque b, int jornada, TipoMano tipo, int cantidad) {
    ManoJornada m = new ManoJornada();
    m.setBuque(b);
    m.setJornada(jornada);
    m.setTipo(tipo);
    m.setCantidad(cantidad);
    em.persist(m);
  }

  private void descarga(Buque b, int jornada, double real) {
    DescargaJornada d = new DescargaJornada();
    d.setBuque(b);
    d.setJornada(jornada);
    d.setFecha(LocalDate.now());
    d.setObjetivoTon(5000.0);
    d.setRealTon(real);
    em.persist(d);
  }

  @Test
  @DisplayName("ritmoPorMaterial suma real y manos por material y excluye jornadas sin manos")
  void ritmoPorMaterial_sumaYExcluyeSinManos() {
    String material = "Clinker-" + System.nanoTime(); // material único para aislar del seed
    Buque a = buque(material);
    Buque b = buque(material);

    // 3 jornadas con manos: real 4000 y 2 manos cada una → sum_real=12000, sum_manos=6.
    mano(a, 1, TipoMano.PALA, 2); descarga(a, 1, 4000);
    mano(a, 2, TipoMano.PALA, 2); descarga(a, 2, 4000);
    mano(b, 1, TipoMano.GRUA, 2); descarga(b, 1, 4000);

    // Jornada SIN manos → debe excluirse (no aporta ni real ni manos).
    descarga(a, 3, 9999);

    em.flush();
    em.clear();

    Object[] fila = descargas.ritmoPorMaterial().stream()
        .filter(f -> material.equals(f[0]))
        .findFirst().orElseThrow();

    double sumReal = ((Number) fila[1]).doubleValue();
    double sumManos = ((Number) fila[2]).doubleValue();
    assertThat(sumReal).isEqualTo(12000.0);   // la jornada sin manos (9999) NO cuenta
    assertThat(sumManos).isEqualTo(6.0);
    assertThat(sumReal / sumManos).isEqualTo(2000.0); // ritmo por mano
  }

  @Test
  @DisplayName("una jornada con real_ton = 0 se excluye del ritmo")
  void ritmoPorMaterial_excluyeRealCero() {
    String material = "Cero-" + System.nanoTime();
    Buque a = buque(material);
    mano(a, 1, TipoMano.PALA, 2); descarga(a, 1, 0); // real 0 → excluida

    em.flush();
    em.clear();

    boolean presente = descargas.ritmoPorMaterial().stream().anyMatch(f -> material.equals(f[0]));
    assertThat(presente).isFalse();
  }
}
