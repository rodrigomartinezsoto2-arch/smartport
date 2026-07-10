package es.psc.smartport.service.impl;

import es.psc.smartport.dto.CampaRequest;
import es.psc.smartport.dto.CampaResponse;
import es.psc.smartport.dto.CampaStockDto;
import es.psc.smartport.dto.StockRequest;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Campa;
import es.psc.smartport.model.CampaStock;
import es.psc.smartport.model.Material;
import es.psc.smartport.repository.CampaRepository;
import es.psc.smartport.repository.CampaStockRepository;
import es.psc.smartport.service.CampaService;
import es.psc.smartport.service.MaterialService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CampaServiceImpl implements CampaService {

  private final CampaRepository campas;
  private final CampaStockRepository stocks;
  private final MaterialService materiales;

  public CampaServiceImpl(CampaRepository campas, CampaStockRepository stocks, MaterialService materiales) {
    this.campas = campas;
    this.stocks = stocks;
    this.materiales = materiales;
  }

  @Override
  @Transactional(readOnly = true)
  public List<CampaResponse> listar() {
    return campas.findAllByOrderByNombreAsc().stream().map(CampaResponse::from).toList();
  }

  @Override
  @Transactional(readOnly = true)
  public CampaResponse obtener(Long id) {
    return CampaResponse.from(buscar(id));
  }

  @Override
  @Transactional
  public CampaResponse crear(CampaRequest req) {
    Campa c = new Campa();
    c.setNombre(req.nombre());
    c.setZona(req.zona());
    c.setCapacidad(req.capacidad());
    return CampaResponse.from(campas.save(c));
  }

  @Override
  @Transactional
  public CampaResponse actualizar(Long id, CampaRequest req) {
    Campa c = buscar(id);
    c.setNombre(req.nombre());
    c.setZona(req.zona());
    c.setCapacidad(req.capacidad());
    return CampaResponse.from(campas.save(c));
  }

  @Override
  @Transactional
  public void eliminar(Long id) {
    if (!campas.existsById(id)) throw ApiException.notFound("Campa no encontrada");
    campas.deleteById(id);
  }

  @Override
  @Transactional
  public CampaStockDto guardarStock(Long campaId, StockRequest req) {
    Campa c = buscar(campaId);
    Material material = materiales.resolver(req.materialId(), req.material(), req.unidad());
    if (material == null) throw ApiException.badRequest("Indica materialId o material (nombre)");

    CampaStock s = stocks.findByCampaIdAndMaterialId(campaId, material.getId())
        .orElseGet(() -> {
          CampaStock nuevo = new CampaStock();
          nuevo.setCampa(c);
          nuevo.setMaterial(material);
          return nuevo;
        });
    if (req.cantidad() != null) s.setCantidad(req.cantidad());
    return CampaStockDto.from(stocks.save(s));
  }

  @Override
  @Transactional
  public CampaStockDto actualizarStock(Long stockId, StockRequest req) {
    CampaStock s = stocks.findById(stockId)
        .orElseThrow(() -> ApiException.notFound("Línea de stock no encontrada"));
    if (req.cantidad() != null) s.setCantidad(req.cantidad());
    if (req.materialId() != null || (req.material() != null && !req.material().isBlank())) {
      Material material = materiales.resolver(req.materialId(), req.material(), req.unidad());
      if (material != null) s.setMaterial(material);
    }
    return CampaStockDto.from(stocks.save(s));
  }

  private Campa buscar(Long id) {
    return campas.findById(id).orElseThrow(() -> ApiException.notFound("Campa no encontrada"));
  }
}
