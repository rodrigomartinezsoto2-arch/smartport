package es.psc.smartport.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * GET /api/health → {"ok": true, "ts": ...}
 * El frontend lo sondea al arrancar para decidir si opera online u offline,
 * por lo que debe mantener exactamente este shape y ser público.
 */
@RestController
@RequestMapping("/api")
public class HealthController {

  @GetMapping("/health")
  public Map<String, Object> health() {
    return Map.of("ok", true, "ts", OffsetDateTime.now());
  }
}
