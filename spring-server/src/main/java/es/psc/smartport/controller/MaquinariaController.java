package es.psc.smartport.controller;

import es.psc.smartport.dto.MaquinariaDetalleResponse;
import es.psc.smartport.dto.MaquinariaRequest;
import es.psc.smartport.dto.MaquinariaResponse;
import es.psc.smartport.service.MaquinariaService;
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

/** /api/maquinaria — mismas rutas que el backend Node. */
@RestController
@RequestMapping("/api/maquinaria")
public class MaquinariaController {

  private final MaquinariaService maquinaria;

  public MaquinariaController(MaquinariaService maquinaria) {
    this.maquinaria = maquinaria;
  }

  @GetMapping
  public List<MaquinariaResponse> listar() {
    return maquinaria.listar();
  }

  @GetMapping("/{id}")
  public MaquinariaDetalleResponse obtener(@PathVariable Long id) {
    return maquinaria.obtener(id);
  }

  @PostMapping
  @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
  public ResponseEntity<MaquinariaResponse> crear(@Valid @RequestBody MaquinariaRequest req) {
    return ResponseEntity.status(HttpStatus.CREATED).body(maquinaria.crear(req));
  }

  @PutMapping("/{id}")
  @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
  public MaquinariaResponse actualizar(@PathVariable Long id, @Valid @RequestBody MaquinariaRequest req) {
    return maquinaria.actualizar(id, req);
  }

  @DeleteMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public Map<String, Boolean> eliminar(@PathVariable Long id) {
    maquinaria.eliminar(id);
    return Map.of("ok", true);
  }
}
