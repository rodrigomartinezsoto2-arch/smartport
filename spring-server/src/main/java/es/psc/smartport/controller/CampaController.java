package es.psc.smartport.controller;

import es.psc.smartport.dto.CampaRequest;
import es.psc.smartport.dto.CampaResponse;
import es.psc.smartport.dto.CampaStockDto;
import es.psc.smartport.dto.StockRequest;
import es.psc.smartport.service.CampaService;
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

/** /api/campas — mismas rutas que el backend Node. */
@RestController
@RequestMapping("/api/campas")
public class CampaController {

  private final CampaService campas;

  public CampaController(CampaService campas) {
    this.campas = campas;
  }

  @GetMapping
  public List<CampaResponse> listar() {
    return campas.listar();
  }

  @GetMapping("/{id}")
  public CampaResponse obtener(@PathVariable Long id) {
    return campas.obtener(id);
  }

  @PostMapping
  @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
  public ResponseEntity<CampaResponse> crear(@Valid @RequestBody CampaRequest req) {
    return ResponseEntity.status(HttpStatus.CREATED).body(campas.crear(req));
  }

  @PutMapping("/{id}")
  @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
  public CampaResponse actualizar(@PathVariable Long id, @Valid @RequestBody CampaRequest req) {
    return campas.actualizar(id, req);
  }

  @PostMapping("/{id}/stock")
  @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
  public ResponseEntity<CampaStockDto> guardarStock(@PathVariable Long id, @RequestBody StockRequest req) {
    return ResponseEntity.status(HttpStatus.CREATED).body(campas.guardarStock(id, req));
  }

  @PutMapping("/stock/{stockId}")
  public CampaStockDto actualizarStock(@PathVariable Long stockId, @RequestBody StockRequest req) {
    return campas.actualizarStock(stockId, req);
  }

  @DeleteMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public Map<String, Boolean> eliminar(@PathVariable Long id) {
    campas.eliminar(id);
    return Map.of("ok", true);
  }
}
