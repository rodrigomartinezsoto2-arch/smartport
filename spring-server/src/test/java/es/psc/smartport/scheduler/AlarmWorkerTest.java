package es.psc.smartport.scheduler;

import es.psc.smartport.model.Alarma;
import es.psc.smartport.model.Almacen;
import es.psc.smartport.model.AlmacenStock;
import es.psc.smartport.model.Campa;
import es.psc.smartport.model.CampaStock;
import es.psc.smartport.model.Estancia;
import es.psc.smartport.model.Material;
import es.psc.smartport.model.SeveridadAlarma;
import es.psc.smartport.model.TipoAlarma;
import es.psc.smartport.model.TipoCamion;
import es.psc.smartport.repository.AlarmaRepository;
import es.psc.smartport.repository.AlmacenStockRepository;
import es.psc.smartport.repository.CampaStockRepository;
import es.psc.smartport.repository.EstanciaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests unitarios del {@link AlarmWorker} (la lógica de negocio más crítica).
 * Reloj fijo para controlar el "tiempo en terminal" de forma determinista y
 * repositorios mockeados: sin base de datos.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT) // run() consulta siempre las 4 queries
class AlarmWorkerTest {

  private static final Instant AHORA = Instant.parse("2026-07-14T12:00:00Z");
  private final Clock clock = Clock.fixed(AHORA, ZoneOffset.UTC);

  @Mock private EstanciaRepository estancias;
  @Mock private AlarmaRepository alarmas;
  @Mock private AlmacenStockRepository almacenStocks;
  @Mock private CampaStockRepository campaStocks;

  private AlarmWorker worker;

  @BeforeEach
  void setUp() {
    worker = new AlarmWorker(estancias, alarmas, almacenStocks, campaStocks, clock);
    // Por defecto no hay nada que procesar; cada test sobreescribe lo suyo.
    when(estancias.findBySalidaEnIsNullOrderByEntradaEnDesc()).thenReturn(List.of());
    when(almacenStocks.findBajoMinimo()).thenReturn(List.of());
    when(campaStocks.findBajoMinimo()).thenReturn(List.of());
    when(alarmas.findByTipoAndResueltaFalse(TipoAlarma.STOCK_MINIMO)).thenReturn(List.of());
  }

  private Estancia estancia(long id, int minutosEnTerminal, TipoCamion tipo) {
    Estancia e = new Estancia();
    e.setId(id);
    e.setMatricula("1234ABC");
    e.setTipo(tipo);
    e.setMaterial(material("Cereal", 500.0));
    e.setEntradaEn(OffsetDateTime.ofInstant(AHORA, ZoneOffset.UTC).minusMinutes(minutosEnTerminal));
    return e;
  }

  private Material material(String nombre, Double stockMinimo) {
    Material m = new Material(nombre, "t", stockMinimo);
    return m;
  }

  // ── Camiones ───────────────────────────────────────────────

  @Test
  @DisplayName("camión por debajo del umbral (9 min) → no crea alarma")
  void camionPorDebajoDelUmbral_noCreaAlarma() {
    when(estancias.findBySalidaEnIsNullOrderByEntradaEnDesc())
        .thenReturn(List.of(estancia(1L, 9, TipoCamion.GRANELES)));
    when(alarmas.findByClave("TRK-1")).thenReturn(Optional.empty());

    worker.run();

    verify(alarmas, never()).save(any());
  }

  @Test
  @DisplayName("camión supera umbral medio (15 min) → alarma CAMION_TIEMPO MEDIA con clave TRK-<id>")
  void camionUmbralMedio_creaAlarmaMedia() {
    Estancia est = estancia(1L, 15, TipoCamion.GRANELES);
    when(estancias.findBySalidaEnIsNullOrderByEntradaEnDesc()).thenReturn(List.of(est));
    when(alarmas.findByClave("TRK-1")).thenReturn(Optional.empty());

    worker.run();

    Alarma guardada = capturarAlarmaGuardada();
    assertThat(guardada.getClave()).isEqualTo("TRK-1");
    assertThat(guardada.getTipo()).isEqualTo(TipoAlarma.CAMION_TIEMPO);
    assertThat(guardada.getSeveridad()).isEqualTo(SeveridadAlarma.MEDIA);
    assertThat(guardada.getEstancia()).isSameAs(est);
  }

  @Test
  @DisplayName("camión supera umbral crítico (25 min) → severidad ALTA")
  void camionUmbralCritico_creaAlarmaAlta() {
    when(estancias.findBySalidaEnIsNullOrderByEntradaEnDesc())
        .thenReturn(List.of(estancia(1L, 25, TipoCamion.GRANELES)));
    when(alarmas.findByClave("TRK-1")).thenReturn(Optional.empty());

    worker.run();

    assertThat(capturarAlarmaGuardada().getSeveridad()).isEqualTo(SeveridadAlarma.ALTA);
  }

  @Test
  @DisplayName("segunda ejecución con la misma estancia → actualiza la MISMA alarma (upsert por clave)")
  void segundaEjecucion_actualizaMismaAlarma() {
    Estancia est = estancia(1L, 25, TipoCamion.GRANELES);
    Alarma existente = new Alarma();
    existente.setId(99L);
    existente.setClave("TRK-1");
    existente.setSeveridad(SeveridadAlarma.MEDIA);
    existente.setResuelta(true); // estaba resuelta: debe reabrirse
    when(estancias.findBySalidaEnIsNullOrderByEntradaEnDesc()).thenReturn(List.of(est));
    when(alarmas.findByClave("TRK-1")).thenReturn(Optional.of(existente));

    worker.run();

    Alarma guardada = capturarAlarmaGuardada();
    assertThat(guardada).isSameAs(existente);       // misma fila, no un insert nuevo
    assertThat(guardada.getId()).isEqualTo(99L);
    assertThat(guardada.getSeveridad()).isEqualTo(SeveridadAlarma.ALTA);
    assertThat(guardada.getResuelta()).isFalse();   // reabierta
  }

  @Test
  @DisplayName("camión que baja del umbral con alarma activa previa → se resuelve")
  void camionBajaDelUmbral_resuelveAlarma() {
    Estancia est = estancia(1L, 5, TipoCamion.GRANELES); // < 10 min
    Alarma activa = new Alarma();
    activa.setId(7L);
    activa.setClave("TRK-1");
    activa.setResuelta(false);
    when(estancias.findBySalidaEnIsNullOrderByEntradaEnDesc()).thenReturn(List.of(est));
    when(alarmas.findByClave("TRK-1")).thenReturn(Optional.of(activa));

    worker.run();

    Alarma guardada = capturarAlarmaGuardada();
    assertThat(guardada).isSameAs(activa);
    assertThat(guardada.getResuelta()).isTrue();
  }

  @Test
  @DisplayName("camión cisterna demorado → la descripción menciona la espera de pala")
  void camionCisterna_mencionaEsperaDePala() {
    when(estancias.findBySalidaEnIsNullOrderByEntradaEnDesc())
        .thenReturn(List.of(estancia(1L, 15, TipoCamion.CISTERNA)));
    when(alarmas.findByClave("TRK-1")).thenReturn(Optional.empty());

    worker.run();

    assertThat(capturarAlarmaGuardada().getDescripcion())
        .containsIgnoringCase("pala");
  }

  // ── Stock ──────────────────────────────────────────────────

  @Test
  @DisplayName("stock de almacén bajo su mínimo propio → alarma STOCK_MINIMO clave STK-A-<id>")
  void stockAlmacenBajoMinimoPropio_creaAlarma() {
    AlmacenStock s = almacenStock(10L, "Trigo", 400.0, 320.0, 500.0); // minimo propio 400 > 320
    when(almacenStocks.findBajoMinimo()).thenReturn(List.of(s));
    when(alarmas.findByClave("STK-A-10")).thenReturn(Optional.empty());

    worker.run();

    Alarma guardada = capturarAlarmaGuardada();
    assertThat(guardada.getClave()).isEqualTo("STK-A-10");
    assertThat(guardada.getTipo()).isEqualTo(TipoAlarma.STOCK_MINIMO);
    assertThat(guardada.getSeveridad()).isEqualTo(SeveridadAlarma.MEDIA); // 320 > 400*0.5
  }

  @Test
  @DisplayName("stock de almacén sin mínimo propio → hereda el mínimo del material")
  void stockAlmacenSinMinimo_heredaMinimoMaterial() {
    // minimo propio null → usa material.stockMinimo (200); cantidad 80 < 200*0.5 → ALTA
    AlmacenStock s = almacenStock(11L, "Fertilizante", null, 80.0, 200.0);
    when(almacenStocks.findBajoMinimo()).thenReturn(List.of(s));
    when(alarmas.findByClave("STK-A-11")).thenReturn(Optional.empty());

    worker.run();

    Alarma guardada = capturarAlarmaGuardada();
    assertThat(guardada.getClave()).isEqualTo("STK-A-11");
    assertThat(guardada.getSeveridad()).isEqualTo(SeveridadAlarma.ALTA);
  }

  @Test
  @DisplayName("stock de campa bajo mínimo → alarma clave STK-C-<id>")
  void stockCampaBajoMinimo_creaAlarma() {
    CampaStock s = campaStock(20L, "Ferralla", 90.0, 100.0);
    when(campaStocks.findBajoMinimo()).thenReturn(List.of(s));
    when(alarmas.findByClave("STK-C-20")).thenReturn(Optional.empty());

    worker.run();

    assertThat(capturarAlarmaGuardada().getClave()).isEqualTo("STK-C-20");
  }

  @Test
  @DisplayName("stock que vuelve por encima del mínimo → la alarma de stock se resuelve sola")
  void stockPorEncimaDelMinimo_resuelveAlarma() {
    Alarma huerfana = new Alarma();
    huerfana.setId(30L);
    huerfana.setClave("STK-A-10"); // ya no está en las 'bajo mínimo'
    huerfana.setTipo(TipoAlarma.STOCK_MINIMO);
    huerfana.setResuelta(false);
    when(almacenStocks.findBajoMinimo()).thenReturn(List.of());
    when(campaStocks.findBajoMinimo()).thenReturn(List.of());
    when(alarmas.findByTipoAndResueltaFalse(TipoAlarma.STOCK_MINIMO)).thenReturn(List.of(huerfana));

    worker.run();

    Alarma guardada = capturarAlarmaGuardada();
    assertThat(guardada).isSameAs(huerfana);
    assertThat(guardada.getResuelta()).isTrue();
  }

  // ── helpers ────────────────────────────────────────────────

  private Alarma capturarAlarmaGuardada() {
    ArgumentCaptor<Alarma> captor = ArgumentCaptor.forClass(Alarma.class);
    verify(alarmas).save(captor.capture());
    return captor.getValue();
  }

  private AlmacenStock almacenStock(long id, String material, Double minimoPropio,
                                    double cantidad, double stockMinimoMaterial) {
    Almacen a = new Almacen();
    a.setNombre("Almacén A");
    AlmacenStock s = new AlmacenStock();
    s.setId(id);
    s.setAlmacen(a);
    s.setMaterial(material(material, stockMinimoMaterial));
    s.setCantidad(cantidad);
    s.setMinimo(minimoPropio);
    return s;
  }

  private CampaStock campaStock(long id, String material, double cantidad, double stockMinimoMaterial) {
    Campa c = new Campa();
    c.setNombre("Campa Norte");
    CampaStock s = new CampaStock();
    s.setId(id);
    s.setCampa(c);
    s.setMaterial(material(material, stockMinimoMaterial));
    s.setCantidad(cantidad);
    return s;
  }
}
