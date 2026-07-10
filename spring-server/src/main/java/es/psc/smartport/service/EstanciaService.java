package es.psc.smartport.service;

import es.psc.smartport.dto.EstanciaPatchRequest;
import es.psc.smartport.dto.EstanciaRequest;
import es.psc.smartport.dto.EstanciaResponse;

import java.util.List;

public interface EstanciaService {

  /** Estancias activas por defecto; {@code todas=true} devuelve el historial completo. */
  List<EstanciaResponse> listar(boolean todas);

  EstanciaResponse obtener(Long id);

  EstanciaResponse crear(EstanciaRequest req);

  EstanciaResponse actualizar(Long id, EstanciaPatchRequest req);

  void eliminar(Long id);
}
