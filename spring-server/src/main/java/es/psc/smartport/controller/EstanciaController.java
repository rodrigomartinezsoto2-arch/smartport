package es.psc.smartport.controller;

import es.psc.smartport.dto.EstanciaPatchRequest;
import es.psc.smartport.dto.EstanciaRequest;
import es.psc.smartport.dto.EstanciaResponse;
import es.psc.smartport.service.EstanciaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * /api/estancias — paso de camiones por la terminal. Todas las rutas solo
 * requieren autenticación (sin rol), igual que el backend Node.
 */
@RestController
@RequestMapping("/api/estancias")
public class EstanciaController {

  private final EstanciaService estancias;

  public EstanciaController(EstanciaService estancias) {
    this.estancias = estancias;
  }

  @GetMapping
  public List<EstanciaResponse> listar(@RequestParam(name = "todas", defaultValue = "false") boolean todas) {
    return estancias.listar(todas);
  }

  @GetMapping("/{id}")
  public EstanciaResponse obtener(@PathVariable Long id) {
    return estancias.obtener(id);
  }

  @PostMapping
  public ResponseEntity<EstanciaResponse> crear(@Valid @RequestBody EstanciaRequest req) {
    return ResponseEntity.status(HttpStatus.CREATED).body(estancias.crear(req));
  }

  @PatchMapping("/{id}")
  public EstanciaResponse actualizar(@PathVariable Long id, @RequestBody EstanciaPatchRequest req) {
    return estancias.actualizar(id, req);
  }

  @DeleteMapping("/{id}")
  public Map<String, Boolean> eliminar(@PathVariable Long id) {
    estancias.eliminar(id);
    return Map.of("ok", true);
  }
}
