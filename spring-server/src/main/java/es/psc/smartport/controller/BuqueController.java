package es.psc.smartport.controller;

import es.psc.smartport.dto.BuqueDetalleResponse;
import es.psc.smartport.dto.BuqueRequest;
import es.psc.smartport.dto.BuqueResponse;
import es.psc.smartport.dto.DescargaJornadaDto;
import es.psc.smartport.dto.DescargaJornadaRequest;
import es.psc.smartport.dto.ManoJornadaDto;
import es.psc.smartport.dto.ManosUpdateRequest;
import es.psc.smartport.dto.ResumenJornadaDto;
import es.psc.smartport.service.BuqueService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
 * /api/buques — mismas rutas que el backend Node, más los endpoints nuevos de
 * descargas/resumen que alimentan el gráfico del dashboard.
 *
 * Lectura: cualquier autenticado. Crear/editar: SUPERVISOR o ADMIN. Borrar: ADMIN.
 */
@RestController
@RequestMapping("/api/buques")
public class BuqueController {

  private final BuqueService buques;

  public BuqueController(BuqueService buques) {
    this.buques = buques;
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

  @GetMapping("/{id}/resumen")
  public List<ResumenJornadaDto> resumen(@PathVariable Long id) {
    return buques.resumen(id);
  }

  @PostMapping("/{id}/descargas")
  @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
  public ResponseEntity<DescargaJornadaDto> registrarDescarga(@PathVariable Long id,
                                                              @Valid @RequestBody DescargaJornadaRequest req) {
    return ResponseEntity.status(HttpStatus.CREATED).body(buques.registrarDescarga(id, req));
  }
}
