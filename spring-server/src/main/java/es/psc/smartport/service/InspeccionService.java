package es.psc.smartport.service;

import es.psc.smartport.dto.InspeccionRequest;
import es.psc.smartport.dto.InspeccionResponse;
import es.psc.smartport.dto.InspeccionZonaDto;
import es.psc.smartport.dto.InspeccionZonaRequest;
import es.psc.smartport.dto.ResolucionRequest;
import es.psc.smartport.dto.ResolverZonaResponse;

import java.util.List;

public interface InspeccionService {

  List<InspeccionResponse> listar(Long buqueId, int limit);

  InspeccionResponse obtener(Long id);

  InspeccionResponse crear(InspeccionRequest req, Long usuarioId);

  /** Añade una zona/daño a una inspección existente. */
  InspeccionZonaDto agregarZona(Long inspeccionId, InspeccionZonaRequest req);

  /** Marca una zona como resuelta y registra (upsert) su resolución. */
  ResolverZonaResponse resolverZona(Long zonaId, ResolucionRequest req, Long usuarioId);

  void eliminar(Long id);
}
