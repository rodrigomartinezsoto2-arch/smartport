package es.psc.smartport.service;

import es.psc.smartport.dto.BuqueDetalleResponse;
import es.psc.smartport.dto.BuqueRequest;
import es.psc.smartport.dto.BuqueResponse;
import es.psc.smartport.dto.ManoJornadaDto;
import es.psc.smartport.dto.ManosUpdateRequest;

import java.util.List;

public interface BuqueService {

  List<BuqueResponse> listar();

  BuqueDetalleResponse obtener(Long id);

  BuqueResponse crear(BuqueRequest req);

  BuqueResponse actualizar(Long id, BuqueRequest req);

  void eliminar(Long id);

  /**
   * Upsert de la plantilla de manos (palas/grúas) de una franja del buque: con cuántas
   * se planifica esa jornada cada día. Las de un turno concreto se declaran al cerrarlo.
   */
  List<ManoJornadaDto> actualizarManos(Long buqueId, Integer jornada, ManosUpdateRequest req);
}
