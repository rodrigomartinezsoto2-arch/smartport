package es.psc.smartport.controller;

import es.psc.smartport.dto.AuthUser;
import es.psc.smartport.dto.InspeccionRequest;
import es.psc.smartport.dto.InspeccionResponse;
import es.psc.smartport.dto.InspeccionZonaDto;
import es.psc.smartport.dto.InspeccionZonaRequest;
import es.psc.smartport.dto.ResolucionRequest;
import es.psc.smartport.dto.ResolverZonaResponse;
import es.psc.smartport.service.InspeccionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * /api/inspecciones — crear inspección/zona y resolver daños solo requiere
 * autenticación (se imputa al usuario del token); borrar: ADMIN. Igual que Node.
 */
@RestController
@RequestMapping("/api/inspecciones")
public class InspeccionController {

  private final InspeccionService inspecciones;

  public InspeccionController(InspeccionService inspecciones) {
    this.inspecciones = inspecciones;
  }

  @GetMapping
  public List<InspeccionResponse> listar(@RequestParam(name = "buqueId", required = false) Long buqueId,
                                         @RequestParam(name = "limit", defaultValue = "50") int limit) {
    return inspecciones.listar(buqueId, limit);
  }

  @GetMapping("/{id}")
  public InspeccionResponse obtener(@PathVariable Long id) {
    return inspecciones.obtener(id);
  }

  @PostMapping
  public ResponseEntity<InspeccionResponse> crear(@Valid @RequestBody InspeccionRequest req,
                                                  @AuthenticationPrincipal AuthUser me) {
    return ResponseEntity.status(HttpStatus.CREATED).body(inspecciones.crear(req, me.id()));
  }

  @PostMapping("/{id}/zonas")
  public ResponseEntity<InspeccionZonaDto> agregarZona(@PathVariable Long id,
                                                       @Valid @RequestBody InspeccionZonaRequest req) {
    return ResponseEntity.status(HttpStatus.CREATED).body(inspecciones.agregarZona(id, req));
  }

  @PostMapping("/zonas/{zonaId}/resolver")
  public ResolverZonaResponse resolverZona(@PathVariable Long zonaId,
                                           @Valid @RequestBody ResolucionRequest req,
                                           @AuthenticationPrincipal AuthUser me) {
    return inspecciones.resolverZona(zonaId, req, me.id());
  }

  @DeleteMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public Map<String, Boolean> eliminar(@PathVariable Long id) {
    inspecciones.eliminar(id);
    return Map.of("ok", true);
  }
}
