package es.psc.smartport.controller;

import es.psc.smartport.dto.BuqueDetalleResponse;
import es.psc.smartport.dto.BuqueRequest;
import es.psc.smartport.dto.BuqueResponse;
import es.psc.smartport.dto.AuthUser;
import es.psc.smartport.dto.CierreJornadaRequest;
import es.psc.smartport.dto.JornadaDto;
import es.psc.smartport.dto.ManoJornadaDto;
import es.psc.smartport.dto.ManosJornadaRequest;
import es.psc.smartport.dto.ManosUpdateRequest;
import es.psc.smartport.dto.SeguimientoBuqueDto;
import es.psc.smartport.service.BuqueService;
import es.psc.smartport.service.JornadaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * /api/buques — CRUD de buques y seguimiento de su descarga por jornadas.
 *
 * Lectura: cualquier autenticado. Crear/editar: SUPERVISOR o ADMIN. Borrar: ADMIN.
 * El cierre de jornada solo exige estar autenticado: lo hace el operario del turno.
 */
@RestController
@RequestMapping("/api/buques")
public class BuqueController {

  private final BuqueService buques;
  private final JornadaService jornadas;

  public BuqueController(BuqueService buques, JornadaService jornadas) {
    this.buques = buques;
    this.jornadas = jornadas;
  }

  @GetMapping
  public List<BuqueResponse> listar() {
    return buques.listar();
  }

  @GetMapping("/{id}")
  public BuqueDetalleResponse obtener(@PathVariable Long id) {
    return buques.obtener(id);
  }

  @PostMapping
  @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
  public ResponseEntity<BuqueResponse> crear(@Valid @RequestBody BuqueRequest req) {
    return ResponseEntity.status(HttpStatus.CREATED).body(buques.crear(req));
  }

  @PutMapping("/{id}")
  @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
  public BuqueResponse actualizar(@PathVariable Long id, @Valid @RequestBody BuqueRequest req) {
    return buques.actualizar(id, req);
  }

  @DeleteMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public Map<String, Boolean> eliminar(@PathVariable Long id) {
    buques.eliminar(id);
    return Map.of("ok", true);
  }

  @PutMapping("/{id}/manos/{jornada}")
  public List<ManoJornadaDto> actualizarManos(@PathVariable Long id,
                                              @PathVariable Integer jornada,
                                              @RequestBody ManosUpdateRequest req) {
    return buques.actualizarManos(id, jornada, req);
  }

  // ── Seguimiento por jornada ────────────────────────────────────────────────

  /**
   * Estado de la descarga: avance por jornadas cerradas, ritmo real, jornada activa con
   * su objetivo y las dos fechas de fin (prevista y proyectada) con su desviación.
   */
  @GetMapping("/{id}/seguimiento")
  public SeguimientoBuqueDto seguimiento(@PathVariable Long id) {
    return jornadas.seguimiento(id);
  }

  @GetMapping("/{id}/jornadas")
  public List<JornadaDto> listarJornadas(@PathVariable Long id) {
    return jornadas.listar(id);
  }

  /**
   * Cierra una jornada con las toneladas realmente descargadas. Es la única vía por la
   * que entra un dato medido, así que basta con estar autenticado: lo hace el operario
   * que termina el turno, igual que en estancias e intervenciones.
   */
  @PostMapping("/{id}/jornadas/cierre")
  public JornadaDto cerrarJornada(@PathVariable Long id,
                                  @Valid @RequestBody CierreJornadaRequest req,
                                  @AuthenticationPrincipal AuthUser usuario) {
    return jornadas.cerrar(id, req, usuario);
  }

  /**
   * Declara las manos de una jornada concreta, que pueden no ser las del plan. Queda
   * marcada como fijada y un cambio de plantilla ya no la sobrescribe.
   */
  @PutMapping("/{id}/jornadas/manos")
  public JornadaDto fijarManosJornada(@PathVariable Long id,
                                      @Valid @RequestBody ManosJornadaRequest req) {
    return jornadas.fijarManos(id, req);
  }
}
