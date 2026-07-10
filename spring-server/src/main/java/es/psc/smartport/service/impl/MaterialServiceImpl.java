package es.psc.smartport.service.impl;

import es.psc.smartport.dto.MaterialDto;
import es.psc.smartport.dto.MaterialRequest;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Material;
import es.psc.smartport.repository.MaterialRepository;
import es.psc.smartport.service.MaterialService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MaterialServiceImpl implements MaterialService {

  private final MaterialRepository materiales;

  public MaterialServiceImpl(MaterialRepository materiales) {
    this.materiales = materiales;
  }

  @Override
  @Transactional(readOnly = true)
  public List<MaterialDto> listar() {
    return materiales.findAllByOrderByNombreAsc().stream().map(MaterialDto::from).toList();
  }

  @Override
  @Transactional
  public MaterialDto crear(MaterialRequest req) {
    materiales.findByNombreIgnoreCase(req.nombre().trim()).ifPresent(m -> {
      throw ApiException.conflict("Ya existe un material con ese nombre");
    });
    Material m = new Material(req.nombre().trim(), req.unidad(), req.stockMinimo());
    return MaterialDto.from(materiales.save(m));
  }

  @Override
  @Transactional
  public Material resolver(Long materialId, String nombre, String unidad) {
    if (materialId != null) {
      return materiales.findById(materialId)
          .orElseThrow(() -> ApiException.notFound("Material no encontrado: " + materialId));
    }
    if (nombre != null && !nombre.isBlank()) {
      String limpio = nombre.trim();
      return materiales.findByNombreIgnoreCase(limpio)
          .orElseGet(() -> materiales.save(new Material(limpio, unidad, null)));
    }
    return null;
  }
}
