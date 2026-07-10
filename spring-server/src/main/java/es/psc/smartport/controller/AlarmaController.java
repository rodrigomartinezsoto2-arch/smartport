package es.psc.smartport.controller;

import es.psc.smartport.dto.AlarmaDto;
import es.psc.smartport.dto.AlarmaResumenDto;
import es.psc.smartport.service.AlarmaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** /api/alarmas — mismas rutas que el backend Node. */
@RestController
@RequestMapping("/api/alarmas")
public class AlarmaController {

  private final AlarmaService alarmas;

  public AlarmaController(AlarmaService alarmas) {
    this.alarmas = alarmas;
  }

  @GetMapping
  public List<AlarmaDto> listar(@RequestParam(name = "resuelta", defaultValue = "false") boolean resuelta) {
    return alarmas.listar(resuelta);
  }

  @GetMapping("/resumen")
  public AlarmaResumenDto resumen() {
    return alarmas.resumen();
  }

  @PatchMapping("/{id}/reconocer")
  public AlarmaDto reconocer(@PathVariable Long id) {
    return alarmas.reconocer(id);
  }

  @PatchMapping("/{id}/resolver")
  public AlarmaDto resolver(@PathVariable Long id) {
    return alarmas.resolver(id);
  }
}
