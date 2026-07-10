package es.psc.smartport.service;

import es.psc.smartport.dto.AlarmaDto;
import es.psc.smartport.dto.AlarmaResumenDto;

import java.util.List;

public interface AlarmaService {

  /** Activas por defecto; {@code incluirResueltas=true} devuelve el histórico. */
  List<AlarmaDto> listar(boolean incluirResueltas);

  AlarmaResumenDto resumen();

  AlarmaDto reconocer(Long id);

  AlarmaDto resolver(Long id);
}
