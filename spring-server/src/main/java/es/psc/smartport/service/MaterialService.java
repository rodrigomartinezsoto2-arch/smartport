package es.psc.smartport.service;

import es.psc.smartport.dto.MaterialDto;
import es.psc.smartport.dto.MaterialRequest;
import es.psc.smartport.model.Material;

import java.util.List;

public interface MaterialService {

  List<MaterialDto> listar();

  MaterialDto crear(MaterialRequest req);

  /**
   * Resuelve un material por id o, en su defecto, por nombre (creándolo si no
   * existe). Devuelve la entidad gestionada para usar en stocks/estancias.
   * Puede devolver null si no se aporta ni id ni nombre.
   */
  Material resolver(Long materialId, String nombre, String unidad);
}
