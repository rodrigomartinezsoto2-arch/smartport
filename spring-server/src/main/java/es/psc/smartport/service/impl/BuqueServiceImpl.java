package es.psc.smartport.service.impl;

import es.psc.smartport.dto.BuqueDetalleResponse;
import es.psc.smartport.dto.BuqueRequest;
import es.psc.smartport.dto.BuqueResponse;
import es.psc.smartport.dto.InspeccionResponse;
import es.psc.smartport.dto.ManoJornadaDto;
import es.psc.smartport.dto.ManosUpdateRequest;
import es.psc.smartport.dto.MaquinariaResumenDto;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Buque;
import es.psc.smartport.model.EstadoBuque;
import es.psc.smartport.model.ManoJornada;
import es.psc.smartport.model.TipoMano;
import es.psc.smartport.repository.BuqueRepository;
import es.psc.smartport.repository.InspeccionRepository;
import es.psc.smartport.repository.ManoJornadaRepository;
import es.psc.smartport.repository.MaquinariaRepository;
import es.psc.smartport.service.BuqueService;
import es.psc.smartport.service.JornadaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class BuqueServiceImpl implements BuqueService {

  private final BuqueRepository buques;
  private final ManoJornadaRepository manos;
  private final MaquinariaRepository maquinaria;
  private final InspeccionRepository inspecciones;
  private final JornadaService jornadasSvc;

  public BuqueServiceImpl(BuqueRepository buques, ManoJornadaRepository manos,
                          MaquinariaRepository maquinaria, InspeccionRepository inspecciones,
                          JornadaService jornadasSvc) {
    this.buques = buques;
    this.manos = manos;
    this.maquinaria = maquinaria;
    this.inspecciones = inspecciones;
    this.jornadasSvc = jornadasSvc;
  }

  @Override
  @Transactional(readOnly = true)
  public List<BuqueResponse> listar() {
    return buques.findAllByOrderByNombreAsc().stream().map(BuqueResponse::from).toList();
  }

  @Override
  @Transactional(readOnly = true)
  public BuqueDetalleResponse obtener(Long id) {
    Buque b = buques.findById(id).orElseThrow(() -> ApiException.notFound("Buque no encontrado"));

    List<MaquinariaResumenDto> maqs = maquinaria.findByBuqueIdOrderByCodigoAsc(id).stream()
        .map(MaquinariaResumenDto::from).toList();
    List<InspeccionResponse> insps = inspecciones.findByBuqueIdOrderByFechaDesc(id).stream()
        .map(InspeccionResponse::from).toList();

    return BuqueDetalleResponse.of(b, maqs, insps);
  }

  @Override
  @Transactional
  public BuqueResponse crear(BuqueRequest req) {
    Buque b = new Buque();
    aplicar(b, req, true);
    Buque guardado = buques.save(b);
    // Fija inicio de descarga y, si ya hay con qué calcularlo, el fin previsto.
    jornadasSvc.asegurarPlan(guardado);
    return BuqueResponse.from(guardado);
  }

  @Override
  @Transactional
  public BuqueResponse actualizar(Long id, BuqueRequest req) {
    Buque b = buques.findById(id).orElseThrow(() -> ApiException.notFound("Buque no encontrado"));
    aplicar(b, req, false);
    Buque guardado = buques.save(b);
    jornadasSvc.asegurarPlan(guardado);
    return BuqueResponse.from(guardado);
  }

  @Override
  @Transactional
  public void eliminar(Long id) {
    if (!buques.existsById(id)) throw ApiException.notFound("Buque no encontrado");
    // inspeccion.buque_id es ON DELETE RESTRICT: sin esta comprobacion el borrado
    // revienta contra la BD y sale un 409 generico de integridad que no dice que lo
    // esta bloqueando. Las manos y descargas si van en CASCADE, y maquinaria en SET NULL.
    int conInspecciones = inspecciones.findByBuqueIdOrderByFechaDesc(id).size();
    if (conInspecciones > 0) {
      throw ApiException.conflict(
          "No se puede eliminar el buque: tiene " + conInspecciones + " inspeccion(es) asociada(s)");
    }
    buques.deleteById(id);
  }

  @Override
  @Transactional
  public List<ManoJornadaDto> actualizarManos(Long buqueId, Integer jornada, ManosUpdateRequest req) {
    Buque b = buques.findById(buqueId).orElseThrow(() -> ApiException.notFound("Buque no encontrado"));
    List<ManoJornadaDto> result = new ArrayList<>();
    if (req.palas() != null) result.add(upsertMano(b, jornada, TipoMano.PALA, req.palas()));
    if (req.gruas() != null) result.add(upsertMano(b, jornada, TipoMano.GRUA, req.gruas()));
    // Cambiar las manos cambia el objetivo de lo que queda por trabajar (las cerradas
    // conservan el suyo), y puede desbloquear el cálculo del fin previsto.
    jornadasSvc.recalcularObjetivosAbiertos(buqueId);
    return result;
  }

  private ManoJornadaDto upsertMano(Buque buque, Integer jornada, TipoMano tipo, Integer cantidad) {
    ManoJornada m = manos.findByBuqueIdAndJornadaAndTipo(buque.getId(), jornada, tipo)
        .orElseGet(() -> {
          ManoJornada nueva = new ManoJornada();
          nueva.setBuque(buque);
          nueva.setJornada(jornada);
          nueva.setTipo(tipo);
          return nueva;
        });
    m.setCantidad(cantidad);
    return ManoJornadaDto.from(manos.save(m));
  }

  /** Vuelca el request sobre la entidad. En update, los null no borran (salvo estado, que se ignora si null). */
  private void aplicar(Buque b, BuqueRequest req, boolean crear) {
    b.setNombre(req.nombre());
    b.setImo(req.imo());
    b.setTipoCarga(req.tipoCarga());
    b.setTotalTon(req.totalTon());
    b.setMuelle(req.muelle());
    b.setEtaInicio(req.etaInicio());
    b.setEtaFin(req.etaFin());
    if (req.jornadasDiarias() != null) b.setJornadasDiarias(req.jornadasDiarias());
    else if (crear) b.setJornadasDiarias(4);
    b.setEstado(parseEstado(req.estado(), crear ? EstadoBuque.OPERATIVO : b.getEstado()));
  }

  private EstadoBuque parseEstado(String estado, EstadoBuque porDefecto) {
    if (estado == null || estado.isBlank()) return porDefecto;
    try {
      return EstadoBuque.valueOf(estado.trim().toUpperCase());
    } catch (IllegalArgumentException e) {
      throw ApiException.badRequest("Estado de buque no válido: " + estado);
    }
  }
}
