package es.psc.smartport.service;

import es.psc.smartport.dto.MaquinariaDetalleResponse;
import es.psc.smartport.dto.MaquinariaRequest;
import es.psc.smartport.dto.MaquinariaResponse;

import java.util.List;

public interface MaquinariaService {

  List<MaquinariaResponse> listar();

  MaquinariaDetalleResponse obtener(Long id);

  MaquinariaResponse crear(MaquinariaRequest req);

  MaquinariaResponse actualizar(Long id, MaquinariaRequest req);

  void eliminar(Long id);
}
