package es.psc.smartport.controller;

import es.psc.smartport.dto.MuelleMaterialDto;
import es.psc.smartport.dto.SalidasMaterialDto;
import es.psc.smartport.service.OperacionesService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * /api/operaciones — agregados del dashboard, calculados sobre movimientos reales
 * (partes de jornada y pesadas de báscula), no sobre datos de atrezo.
 *
 * <p>Solo lectura: cualquier usuario autenticado.
 */
@RestController
@RequestMapping("/api/operaciones")
public class OperacionesController {

  private final OperacionesService operaciones;

  public OperacionesController(OperacionesService operaciones) {
    this.operaciones = operaciones;
  }

  /** Salidas de material por camión, por franja. Sin fecha, las de hoy. */
  @GetMapping("/salidas")
  public SalidasMaterialDto salidas(
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
    return operaciones.salidas(fecha);
  }

  /** Material que queda en el muelle: descargado menos retirado por camión. */
  @GetMapping("/muelle")
  public MuelleMaterialDto muelle() {
    return operaciones.muelle();
  }
}
