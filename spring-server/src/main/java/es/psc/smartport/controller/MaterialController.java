package es.psc.smartport.controller;

import es.psc.smartport.dto.MaterialDto;
import es.psc.smartport.dto.MaterialRequest;
import es.psc.smartport.service.MaterialService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** /api/materiales — catálogo de materiales (para poblar selects del frontend). */
@RestController
@RequestMapping("/api/materiales")
public class MaterialController {

  private final MaterialService materiales;

  public MaterialController(MaterialService materiales) {
    this.materiales = materiales;
  }

  @GetMapping
  public List<MaterialDto> listar() {
    return materiales.listar();
  }

  @PostMapping
  @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
  public ResponseEntity<MaterialDto> crear(@Valid @RequestBody MaterialRequest req) {
    return ResponseEntity.status(HttpStatus.CREATED).body(materiales.crear(req));
  }
}
