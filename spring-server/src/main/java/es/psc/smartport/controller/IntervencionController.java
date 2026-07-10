package es.psc.smartport.controller;

import es.psc.smartport.dto.AuthUser;
import es.psc.smartport.dto.IntervencionRequest;
import es.psc.smartport.dto.IntervencionResponse;
import es.psc.smartport.service.IntervencionService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * /api/intervenciones — crear solo requiere autenticación (se imputa al usuario
 * del token); editar: SUPERVISOR/ADMIN; borrar: ADMIN. Igual que el backend Node.
 */
@RestController
@RequestMapping("/api/intervenciones")
public class IntervencionController {

  private final IntervencionService intervenciones;

  public IntervencionController(IntervencionService intervenciones) {
    this.intervenciones = intervenciones;
  }

  @GetMapping
  public List<IntervencionResponse> listar(@RequestParam(name = "maquinariaId", required = false) Long maquinariaId,
                                           @RequestParam(name = "limit", defaultValue = "100") int limit) {
    return intervenciones.listar(maquinariaId, limit);
  }

  @GetMapping("/{id}")
  public IntervencionResponse obtener(@PathVariable Long id) {
    return intervenciones.obtener(id);
  }

  @PostMapping
  public ResponseEntity<IntervencionResponse> crear(@Valid @RequestBody IntervencionRequest req,
                                                    @AuthenticationPrincipal AuthUser me) {
    return ResponseEntity.status(HttpStatus.CREATED).body(intervenciones.crear(req, me.id()));
  }

  @PutMapping("/{id}")
  @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
  public IntervencionResponse actualizar(@PathVariable Long id, @Valid @RequestBody IntervencionRequest req) {
    return intervenciones.actualizar(id, req);
  }

  @DeleteMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public Map<String, Boolean> eliminar(@PathVariable Long id) {
    intervenciones.eliminar(id);
    return Map.of("ok", true);
  }
}
