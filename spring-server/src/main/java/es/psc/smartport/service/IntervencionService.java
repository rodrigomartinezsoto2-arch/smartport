package es.psc.smartport.service;

import es.psc.smartport.dto.IntervencionRequest;
import es.psc.smartport.dto.IntervencionResponse;

import java.util.List;

public interface IntervencionService {

  List<IntervencionResponse> listar(Long maquinariaId, int limit);

  IntervencionResponse obtener(Long id);

  /** Crea una intervención imputada al usuario autenticado. */
  IntervencionResponse crear(IntervencionRequest req, Long usuarioId);

  IntervencionResponse actualizar(Long id, IntervencionRequest req);

  void eliminar(Long id);
}
