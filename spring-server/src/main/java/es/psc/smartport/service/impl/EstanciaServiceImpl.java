package es.psc.smartport.service.impl;

import es.psc.smartport.dto.AlarmaDto;
import es.psc.smartport.dto.EstanciaPatchRequest;
import es.psc.smartport.dto.EstanciaRequest;
import es.psc.smartport.dto.EstanciaResponse;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Alarma;
import es.psc.smartport.model.AlmacenStock;
import es.psc.smartport.model.CampaStock;
import es.psc.smartport.model.EstadoCamion;
import es.psc.smartport.model.Estancia;
import es.psc.smartport.model.Material;
import es.psc.smartport.model.TipoCamion;
import es.psc.smartport.repository.AlarmaRepository;
import es.psc.smartport.repository.AlmacenRepository;
import es.psc.smartport.repository.AlmacenStockRepository;
import es.psc.smartport.repository.CampaRepository;
import es.psc.smartport.repository.CampaStockRepository;
import es.psc.smartport.repository.EstanciaRepository;
import es.psc.smartport.service.EstanciaService;
import es.psc.smartport.service.MaterialService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class EstanciaServiceImpl implements EstanciaService {

  private final EstanciaRepository estancias;
  private final AlarmaRepository alarmas;
  private final MaterialService materiales;
  private final AlmacenRepository almacenes;
  private final AlmacenStockRepository almacenStocks;
  private final CampaRepository campas;
  private final CampaStockRepository campaStocks;

  public EstanciaServiceImpl(EstanciaRepository estancias, AlarmaRepository alarmas, MaterialService materiales,
                             AlmacenRepository almacenes, AlmacenStockRepository almacenStocks,
                             CampaRepository campas, CampaStockRepository campaStocks) {
    this.estancias = estancias;
    this.alarmas = alarmas;
    this.materiales = materiales;
    this.almacenes = almacenes;
    this.almacenStocks = almacenStocks;
    this.campas = campas;
    this.campaStocks = campaStocks;
  }

  @Override
  @Transactional(readOnly = true)
  public List<EstanciaResponse> listar(boolean todas) {
    List<Estancia> lista = todas
        ? estancias.findAllByOrderByEntradaEnDesc()
        : estancias.findBySalidaEnIsNullOrderByEntradaEnDesc();
    return lista.stream().map(this::toResponse).toList();
  }

  @Override
  @Transactional(readOnly = true)
  public EstanciaResponse obtener(Long id) {
    return toResponse(buscar(id));
  }

  @Override
  @Transactional
  public EstanciaResponse crear(EstanciaRequest req) {
    Estancia e = new Estancia();
    e.setMatricula(req.matricula().toUpperCase().trim());
    e.setMaterial(materiales.resolver(req.materialId(), req.material(), null));
    e.setCliente(req.cliente());
    e.setTipo(parseTipo(req.tipo(), TipoCamion.GRANELES));
    e.setAcceso(req.acceso());
    e.setBascula(req.bascula());
    e.setAlmacen(req.almacen());
    e.setPesoEntrada(req.pesoEntrada());
    e.setEstado(EstadoCamion.ENTRANDO);
    return toResponse(estancias.save(e));
  }

  @Override
  @Transactional
  public EstanciaResponse actualizar(Long id, EstanciaPatchRequest req) {
    Estancia e = buscar(id);
    boolean estabaAbierta = e.getSalidaEn() == null;

    if (req.estado() != null) e.setEstado(parseEstado(req.estado()));
    if (req.tipo() != null) e.setTipo(parseTipo(req.tipo(), e.getTipo()));
    if (req.cliente() != null) e.setCliente(req.cliente());
    if (req.acceso() != null) e.setAcceso(req.acceso());
    if (req.bascula() != null) e.setBascula(req.bascula());
    if (req.almacen() != null) e.setAlmacen(req.almacen());
    if (req.pesoEntrada() != null) e.setPesoEntrada(req.pesoEntrada());
    if (req.pesoSalida() != null) e.setPesoSalida(req.pesoSalida());
    if (req.materialId() != null || (req.material() != null && !req.material().isBlank())) {
      e.setMaterial(materiales.resolver(req.materialId(), req.material(), null));
    }
    if (req.salidaEn() != null) e.setSalidaEn(parseSalida(req.salidaEn()));

    Estancia guardada = estancias.save(e);

    // Al finalizar (transición a con salida): resolver alarmas activas y actualizar stock.
    if (estabaAbierta && guardada.getSalidaEn() != null) {
      resolverAlarmas(guardada);
      actualizarStock(guardada);
    }
    return toResponse(guardada);
  }

  @Override
  @Transactional
  public void eliminar(Long id) {
    if (!estancias.existsById(id)) throw ApiException.notFound("Estancia no encontrada");
    estancias.deleteById(id);
  }

  // ── helpers ────────────────────────────────────────────────

  private Estancia buscar(Long id) {
    return estancias.findById(id).orElseThrow(() -> ApiException.notFound("Estancia no encontrada"));
  }

  private EstanciaResponse toResponse(Estancia e) {
    List<AlarmaDto> activas = alarmas.findByEstanciaIdAndResueltaFalse(e.getId()).stream()
        .map(AlarmaDto::from).toList();
    return EstanciaResponse.from(e, activas);
  }

  private void resolverAlarmas(Estancia e) {
    for (Alarma a : alarmas.findByEstanciaIdAndResueltaFalse(e.getId())) {
      a.setResuelta(true);
      alarmas.save(a);
    }
  }

  /**
   * Regla de negocio: al finalizar una estancia, si tiene material y un destino
   * (texto {@code almacen}) que coincide con un almacén o campa existente,
   * se incrementa su stock con la cantidad manipulada.
   */
  private void actualizarStock(Estancia e) {
    Material material = e.getMaterial();
    if (material == null || e.getAlmacen() == null || e.getAlmacen().isBlank()) return;

    double cantidad = cantidadManipulada(e);
    if (cantidad <= 0) return;

    String destino = e.getAlmacen().trim();

    var almacen = almacenes.findFirstByNombreIgnoreCase(destino);
    if (almacen.isPresent()) {
      var a = almacen.get();
      AlmacenStock s = almacenStocks.findByAlmacenIdAndMaterialId(a.getId(), material.getId())
          .orElseGet(() -> {
            AlmacenStock nuevo = new AlmacenStock();
            nuevo.setAlmacen(a);
            nuevo.setMaterial(material);
            nuevo.setCantidad(0.0);
            return nuevo;
          });
      s.setCantidad(s.getCantidad() + cantidad);
      almacenStocks.save(s);
      return;
    }

    var campa = campas.findFirstByNombreIgnoreCase(destino);
    if (campa.isPresent()) {
      var c = campa.get();
      CampaStock s = campaStocks.findByCampaIdAndMaterialId(c.getId(), material.getId())
          .orElseGet(() -> {
            CampaStock nuevo = new CampaStock();
            nuevo.setCampa(c);
            nuevo.setMaterial(material);
            nuevo.setCantidad(0.0);
            return nuevo;
          });
      s.setCantidad(s.getCantidad() + cantidad);
      campaStocks.save(s);
    }
  }

  /** Cantidad descargada/cargada: diferencia de pesadas si hay ambas, si no la de entrada. */
  private double cantidadManipulada(Estancia e) {
    if (e.getPesoEntrada() != null && e.getPesoSalida() != null) {
      return Math.abs(e.getPesoEntrada() - e.getPesoSalida());
    }
    return e.getPesoEntrada() != null ? e.getPesoEntrada() : 0;
  }

  private OffsetDateTime parseSalida(String valor) {
    if ("now".equalsIgnoreCase(valor.trim())) return OffsetDateTime.now();
    try {
      return OffsetDateTime.parse(valor.trim());
    } catch (Exception ex) {
      throw ApiException.badRequest("Fecha de salida no válida: " + valor);
    }
  }

  private TipoCamion parseTipo(String tipo, TipoCamion porDefecto) {
    if (tipo == null || tipo.isBlank()) return porDefecto;
    try {
      return TipoCamion.valueOf(tipo.trim().toUpperCase().replace(' ', '_'));
    } catch (IllegalArgumentException e) {
      return porDefecto;
    }
  }

  private EstadoCamion parseEstado(String estado) {
    try {
      return EstadoCamion.valueOf(estado.trim().toUpperCase().replaceAll("\\s+", "_"));
    } catch (IllegalArgumentException e) {
      throw ApiException.badRequest("Estado de camión no válido: " + estado);
    }
  }
}
