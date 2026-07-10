package es.psc.smartport.controller;

import es.psc.smartport.dto.AlmacenRequest;
import es.psc.smartport.dto.AlmacenResponse;
import es.psc.smartport.dto.AlmacenStockDto;
import es.psc.smartport.dto.StockRequest;
import es.psc.smartport.service.AlmacenService;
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

/** /api/almacenes — mismas rutas que el backend Node. */
@RestController
@RequestMapping("/api/almacenes")
public class AlmacenController {

  private final AlmacenService almacenes;

  public AlmacenController(AlmacenService almacenes) {
    this.almacenes = almacenes;
  }

  @GetMapping
  public List<AlmacenResponse> listar() {
    return almacenes.listar();
  }

  @GetMapping("/{id}")
  public AlmacenResponse obtener(@PathVariable Long id) {
    return almacenes.obtener(id);
  }

  @PostMapping
  @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
  public ResponseEntity<AlmacenResponse> crear(@Valid @RequestBody AlmacenRequest req) {
    return ResponseEntity.status(HttpStatus.CREATED).body(almacenes.crear(req));
  }

  @PutMapping("/{id}")
  @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
  public AlmacenResponse actualizar(@PathVariable Long id, @Valid @RequestBody AlmacenRequest req) {
    return almacenes.actualizar(id, req);
  }

  @PostMapping("/{id}/stock")
  @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
  public ResponseEntity<AlmacenStockDto> guardarStock(@PathVariable Long id, @RequestBody StockRequest req) {
    return ResponseEntity.status(HttpStatus.CREATED).body(almacenes.guardarStock(id, req));
  }

  @PutMapping("/stock/{stockId}")
  public AlmacenStockDto actualizarStock(@PathVariable Long stockId, @RequestBody StockRequest req) {
    return almacenes.actualizarStock(stockId, req);
  }

  @DeleteMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public Map<String, Boolean> eliminar(@PathVariable Long id) {
    almacenes.eliminar(id);
    return Map.of("ok", true);
  }
}
