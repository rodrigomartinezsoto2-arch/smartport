package es.psc.smartport.scheduler;

import es.psc.smartport.model.Alarma;
import es.psc.smartport.model.AlmacenStock;
import es.psc.smartport.model.CampaStock;
import es.psc.smartport.model.Estancia;
import es.psc.smartport.model.SeveridadAlarma;
import es.psc.smartport.model.TipoAlarma;
import es.psc.smartport.repository.AlarmaRepository;
import es.psc.smartport.repository.AlmacenStockRepository;
import es.psc.smartport.repository.CampaStockRepository;
import es.psc.smartport.repository.EstanciaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Worker de alarmas. Cada 60 s revisa:
 *  - camiones que llevan demasiado tiempo en la terminal sin salida (CAMION_TIEMPO)
 *  - existencias por debajo del mínimo en almacenes/campas (STOCK_MINIMO)
 *
 * Deduplica con el campo {@code clave} (upsert): re-ejecutar no crea duplicados.
 * Sustituye al setInterval del alarmWorker.js del backend Node.
 */
@Component
public class AlarmWorker {

  private static final Logger log = LoggerFactory.getLogger(AlarmWorker.class);

  private static final long ALERT_MIN = 10;  // umbral para alarma MEDIA
  private static final long CRIT_MIN = 20;   // escala a ALTA

  private final EstanciaRepository estancias;
  private final AlarmaRepository alarmas;
  private final AlmacenStockRepository almacenStocks;
  private final CampaStockRepository campaStocks;
  private final Clock clock;

  public AlarmWorker(EstanciaRepository estancias, AlarmaRepository alarmas,
                     AlmacenStockRepository almacenStocks, CampaStockRepository campaStocks,
                     Clock clock) {
    this.estancias = estancias;
    this.alarmas = alarmas;
    this.almacenStocks = almacenStocks;
    this.campaStocks = campaStocks;
    this.clock = clock;
  }

  @Scheduled(fixedRate = 60_000)
  @Transactional
  public void run() {
    try {
      checkTruckAlarms();
      checkStockAlarms();
    } catch (Exception e) {
      log.error("[AlarmWorker] Error: {}", e.getMessage(), e);
    }
  }

  // ── Camiones ───────────────────────────────────────────────

  private void checkTruckAlarms() {
    for (Estancia est : estancias.findBySalidaEnIsNullOrderByEntradaEnDesc()) {
      if (est.getEntradaEn() == null) continue;
      long minutos = Duration.between(est.getEntradaEn(), OffsetDateTime.now(clock)).toMinutes();
      String clave = "TRK-" + est.getId();

      if (minutos < ALERT_MIN) {
        resolver(clave);
        continue;
      }

      SeveridadAlarma severidad = minutos >= CRIT_MIN ? SeveridadAlarma.ALTA : SeveridadAlarma.MEDIA;
      String titulo = "Camión " + est.getMatricula() + " — " + minutos + " min sin salida";

      Alarma a = alarmas.findByClave(clave).orElseGet(Alarma::new);
      a.setClave(clave);
      a.setTipo(TipoAlarma.CAMION_TIEMPO);
      a.setSeveridad(severidad);
      a.setTitulo(titulo);
      a.setDescripcion(descripcionCamion(est, minutos));
      a.setOrigen("TRK-" + est.getMatricula());
      a.setEstancia(est);
      if (a.getId() != null) a.setResuelta(false); // reabrir si estaba resuelta
      alarmas.save(a);
    }
  }

  private String descripcionCamion(Estancia est, long minutos) {
    String material = est.getMaterial() != null ? est.getMaterial().getNombre() : "sin material";
    String base = est.getMatricula() + " · " + material + " · " + minutos + " min en terminal sin pesada de salida.";
    if (est.getTipo() != null && est.getTipo().name().equals("CISTERNA")) {
      return base + " Camión cisterna — posiblemente esperando asignación de pala.";
    }
    if (minutos >= CRIT_MIN) {
      return base + " Tiempo crítico — revisar asignación urgente.";
    }
    return base + " Verificar estado en báscula.";
  }

  // ── Stock ──────────────────────────────────────────────────

  private void checkStockAlarms() {
    Set<String> activas = new HashSet<>();

    for (AlmacenStock s : almacenStocks.findBajoMinimo()) {
      Double minimo = s.getMinimo() != null ? s.getMinimo() : s.getMaterial().getStockMinimo();
      String clave = "STK-A-" + s.getId();
      activas.add(clave);
      upsertStock(clave, s.getMaterial().getNombre(), s.getAlmacen().getNombre(),
          s.getCantidad(), minimo, s.getMaterial().getUnidad());
    }

    for (CampaStock s : campaStocks.findBajoMinimo()) {
      Double minimo = s.getMaterial().getStockMinimo();
      String clave = "STK-C-" + s.getId();
      activas.add(clave);
      upsertStock(clave, s.getMaterial().getNombre(), s.getCampa().getNombre(),
          s.getCantidad(), minimo, s.getMaterial().getUnidad());
    }

    // Resolver las alarmas de stock cuyo material ya no está por debajo del mínimo.
    for (Alarma a : alarmas.findByTipoAndResueltaFalse(TipoAlarma.STOCK_MINIMO)) {
      if (a.getClave() != null && !activas.contains(a.getClave())) {
        a.setResuelta(true);
        alarmas.save(a);
      }
    }
  }

  private void upsertStock(String clave, String material, String ubicacion,
                           double cantidad, Double minimo, String unidad) {
    SeveridadAlarma severidad;
    if (cantidad <= 0) severidad = SeveridadAlarma.CRITICA;
    else if (minimo != null && cantidad < minimo * 0.5) severidad = SeveridadAlarma.ALTA;
    else severidad = SeveridadAlarma.MEDIA;

    String u = unidad != null ? unidad : "ud";
    String titulo = "Stock bajo: " + material + " en " + ubicacion;
    String descripcion = material + " en " + ubicacion + ": " + cantidad + " " + u
        + (minimo != null ? " (mínimo " + minimo + " " + u + ")." : ".");

    Alarma a = alarmas.findByClave(clave).orElseGet(Alarma::new);
    a.setClave(clave);
    a.setTipo(TipoAlarma.STOCK_MINIMO);
    a.setSeveridad(severidad);
    a.setTitulo(titulo);
    a.setDescripcion(descripcion);
    a.setOrigen(clave);
    if (a.getId() != null) a.setResuelta(false);
    alarmas.save(a);
  }

  private void resolver(String clave) {
    alarmas.findByClave(clave).filter(a -> !a.getResuelta()).ifPresent(a -> {
      a.setResuelta(true);
      alarmas.save(a);
    });
  }
}
