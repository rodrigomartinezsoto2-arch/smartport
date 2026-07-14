package es.psc.smartport.repository;

import es.psc.smartport.model.Alarma;
import es.psc.smartport.model.Almacen;
import es.psc.smartport.model.AlmacenStock;
import es.psc.smartport.model.Campa;
import es.psc.smartport.model.CampaStock;
import es.psc.smartport.model.EstadoCamion;
import es.psc.smartport.model.Estancia;
import es.psc.smartport.model.Material;
import es.psc.smartport.model.SeveridadAlarma;
import es.psc.smartport.model.TipoAlarma;
import es.psc.smartport.support.AbstractRepositoryTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** Verifica los query methods y @Query críticos contra PostgreSQL real. */
class QueryMethodTest extends AbstractRepositoryTest {

  @Autowired private TestEntityManager em;
  @Autowired private EstanciaRepository estancias;
  @Autowired private AlarmaRepository alarmas;
  @Autowired private AlmacenStockRepository almacenStocks;
  @Autowired private CampaStockRepository campaStocks;

  @Test
  @DisplayName("findBySalidaEnIsNull...: devuelve solo estancias activas (sin salida)")
  void estanciasActivas_soloSinSalida() {
    Estancia activa = new Estancia();
    activa.setMatricula("TEST-ACTIVA");
    activa.setEstado(EstadoCamion.EN_CURSO);
    em.persist(activa);

    Estancia cerrada = new Estancia();
    cerrada.setMatricula("TEST-CERRADA");
    cerrada.setEstado(EstadoCamion.FINALIZADO);
    cerrada.setSalidaEn(OffsetDateTime.now());
    em.persist(cerrada);
    em.flush();

    List<Estancia> activas = estancias.findBySalidaEnIsNullOrderByEntradaEnDesc();

    assertThat(activas).extracting(Estancia::getMatricula).contains("TEST-ACTIVA");
    assertThat(activas).extracting(Estancia::getMatricula).doesNotContain("TEST-CERRADA");
    assertThat(activas).allMatch(e -> e.getSalidaEn() == null);
  }

  @Test
  @DisplayName("AlarmaRepository.findByClave: localiza por clave sintética")
  void findByClave_localiza() {
    Alarma a = new Alarma();
    a.setClave("TRK-QUERY-1");
    a.setTipo(TipoAlarma.CAMION_TIEMPO);
    a.setSeveridad(SeveridadAlarma.MEDIA);
    a.setTitulo("t");
    em.persistAndFlush(a);

    Optional<Alarma> encontrada = alarmas.findByClave("TRK-QUERY-1");
    assertThat(encontrada).isPresent();
    assertThat(encontrada.get().getSeveridad()).isEqualTo(SeveridadAlarma.MEDIA);
  }

  @Test
  @DisplayName("contarActivasPorSeveridad: agrupa solo las no resueltas por severidad")
  void contarActivasPorSeveridad_agrupa() {
    em.persistAndFlush(alarmaActiva("Q-ALTA-1", SeveridadAlarma.ALTA, false));
    em.persistAndFlush(alarmaActiva("Q-ALTA-2", SeveridadAlarma.ALTA, false));
    em.persistAndFlush(alarmaActiva("Q-RESUELTA", SeveridadAlarma.ALTA, true)); // no cuenta

    long alta = alarmas.contarActivasPorSeveridad().stream()
        .filter(row -> row[0] == SeveridadAlarma.ALTA)
        .mapToLong(row -> ((Number) row[1]).longValue())
        .findFirst().orElse(0);

    assertThat(alta).isEqualTo(2);
  }

  @Test
  @DisplayName("AlmacenStockRepository.findBajoMinimo: mínimo propio y heredado del material")
  void almacenBajoMinimo() {
    Almacen a = new Almacen();
    a.setNombre("Alm Query");
    a.setTipo("Cubierto");
    em.persist(a);
    Material m = new Material("MatQuery", "t", 500.0);
    em.persist(m);

    AlmacenStock bajoPropio = stock(a, m, 100.0, 300.0);   // 100 < mínimo propio 300
    AlmacenStock bajoHeredado = stock(a, materialNuevo("MatQuery2", 400.0, em), 50.0, null); // 50 < 400 material
    AlmacenStock ok = stock(a, materialNuevo("MatQuery3", 100.0, em), 999.0, null);          // por encima
    em.persist(bajoPropio);
    em.persist(bajoHeredado);
    em.persist(ok);
    em.flush();

    List<Long> ids = almacenStocks.findBajoMinimo().stream().map(AlmacenStock::getId).toList();
    assertThat(ids).contains(bajoPropio.getId(), bajoHeredado.getId());
    assertThat(ids).doesNotContain(ok.getId());
  }

  @Test
  @DisplayName("CampaStockRepository.findBajoMinimo: usa el mínimo del material")
  void campaBajoMinimo() {
    Campa c = new Campa();
    c.setNombre("Campa Query");
    em.persist(c);
    Material bajo = new Material("MatCampaBajo", "t", 100.0);
    em.persist(bajo);
    Material alto = new Material("MatCampaAlto", "t", 100.0);
    em.persist(alto);

    CampaStock sBajo = campaStock(c, bajo, 40.0);   // 40 < 100
    CampaStock sAlto = campaStock(c, alto, 500.0);  // 500 > 100
    em.persist(sBajo);
    em.persist(sAlto);
    em.flush();

    List<Long> ids = campaStocks.findBajoMinimo().stream().map(CampaStock::getId).toList();
    assertThat(ids).contains(sBajo.getId());
    assertThat(ids).doesNotContain(sAlto.getId());
  }

  // ── helpers ────────────────────────────────────────────────

  private Alarma alarmaActiva(String clave, SeveridadAlarma sev, boolean resuelta) {
    Alarma a = new Alarma();
    a.setClave(clave);
    a.setTipo(TipoAlarma.SISTEMA);
    a.setSeveridad(sev);
    a.setTitulo("t");
    a.setResuelta(resuelta);
    return a;
  }

  private Material materialNuevo(String nombre, Double min, TestEntityManager em) {
    Material m = new Material(nombre, "t", min);
    em.persist(m);
    return m;
  }

  private AlmacenStock stock(Almacen a, Material m, double cantidad, Double minimo) {
    AlmacenStock s = new AlmacenStock();
    s.setAlmacen(a);
    s.setMaterial(m);
    s.setCantidad(cantidad);
    s.setMinimo(minimo);
    return s;
  }

  private CampaStock campaStock(Campa c, Material m, double cantidad) {
    CampaStock s = new CampaStock();
    s.setCampa(c);
    s.setMaterial(m);
    s.setCantidad(cantidad);
    return s;
  }
}
