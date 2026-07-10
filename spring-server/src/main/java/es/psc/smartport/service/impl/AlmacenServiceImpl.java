package es.psc.smartport.service.impl;

import es.psc.smartport.dto.AlmacenRequest;
import es.psc.smartport.dto.AlmacenResponse;
import es.psc.smartport.dto.AlmacenStockDto;
import es.psc.smartport.dto.StockRequest;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Almacen;
import es.psc.smartport.model.AlmacenStock;
import es.psc.smartport.model.Material;
import es.psc.smartport.repository.AlmacenRepository;
import es.psc.smartport.repository.AlmacenStockRepository;
import es.psc.smartport.service.AlmacenService;
import es.psc.smartport.service.MaterialService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AlmacenServiceImpl implements AlmacenService {

  private final AlmacenRepository almacenes;
  private final AlmacenStockRepository stocks;
  private final MaterialService materiales;

  public AlmacenServiceImpl(AlmacenRepository almacenes, AlmacenStockRepository stocks, MaterialService materiales) {
    this.almacenes = almacenes;
    this.stocks = stocks;
    this.materiales = materiales;
  }

  @Override
  @Transactional(readOnly = true)
  public List<AlmacenResponse> listar() {
    return almacenes.findAllByOrderByNombreAsc().stream().map(AlmacenResponse::from).toList();
  }

  @Override
  @Transactional(readOnly = true)
  public AlmacenResponse obtener(Long id) {
    return AlmacenResponse.from(buscar(id));
  }

  @Override
  @Transactional
  public AlmacenResponse crear(AlmacenRequest req) {
    Almacen a = new Almacen();
    a.setNombre(req.nombre());
    a.setTipo(req.tipo());
    a.setUbicacion(req.ubicacion());
    return AlmacenResponse.from(almacenes.save(a));
  }

  @Override
  @Transactional
  public AlmacenResponse actualizar(Long id, AlmacenRequest req) {
    Almacen a = buscar(id);
    a.setNombre(req.nombre());
    a.setTipo(req.tipo());
    a.setUbicacion(req.ubicacion());
    return AlmacenResponse.from(almacenes.save(a));
  }

  @Override
  @Transactional
  public void eliminar(Long id) {
    if (!almacenes.existsById(id)) throw ApiException.notFound("Almacén no encontrado");
    almacenes.deleteById(id);
  }

  @Override
  @Transactional
  public AlmacenStockDto guardarStock(Long almacenId, StockRequest req) {
    Almacen a = buscar(almacenId);
    Material material = materiales.resolver(req.materialId(), req.material(), req.unidad());
    if (material == null) throw ApiException.badRequest("Indica materialId o material (nombre)");

    AlmacenStock s = stocks.findByAlmacenIdAndMaterialId(almacenId, material.getId())
        .orElseGet(() -> {
          AlmacenStock nuevo = new AlmacenStock();
          nuevo.setAlmacen(a);
          nuevo.setMaterial(material);
          return nuevo;
        });
    if (req.cantidad() != null) s.setCantidad(req.cantidad());
    if (req.minimo() != null) s.setMinimo(req.minimo());
    return AlmacenStockDto.from(stocks.save(s));
  }

  @Override
  @Transactional
  public AlmacenStockDto actualizarStock(Long stockId, StockRequest req) {
    AlmacenStock s = stocks.findById(stockId)
        .orElseThrow(() -> ApiException.notFound("Línea de stock no encontrada"));
    if (req.cantidad() != null) s.setCantidad(req.cantidad());
    if (req.minimo() != null) s.setMinimo(req.minimo());
    if (req.materialId() != null || (req.material() != null && !req.material().isBlank())) {
      Material material = materiales.resolver(req.materialId(), req.material(), req.unidad());
      if (material != null) s.setMaterial(material);
    }
    return AlmacenStockDto.from(stocks.save(s));
  }

  private Almacen buscar(Long id) {
    return almacenes.findById(id).orElseThrow(() -> ApiException.notFound("Almacén no encontrado"));
  }
}
