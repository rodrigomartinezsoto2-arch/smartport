package es.psc.smartport.service.impl;

import es.psc.smartport.dto.BuqueDetalleResponse;
import es.psc.smartport.dto.BuqueRequest;
import es.psc.smartport.dto.BuqueResponse;
import es.psc.smartport.dto.DescargaJornadaDto;
import es.psc.smartport.dto.DescargaJornadaRequest;
import es.psc.smartport.dto.InspeccionResponse;
import es.psc.smartport.dto.ManoJornadaDto;
import es.psc.smartport.dto.ManosUpdateRequest;
import es.psc.smartport.dto.MaquinariaResumenDto;
import es.psc.smartport.dto.ResumenJornadaDto;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Buque;
import es.psc.smartport.model.DescargaJornada;
import es.psc.smartport.model.EstadoBuque;
import es.psc.smartport.model.ManoJornada;
import es.psc.smartport.model.TipoMano;
import es.psc.smartport.repository.BuqueRepository;
import es.psc.smartport.repository.DescargaJornadaRepository;
import es.psc.smartport.repository.InspeccionRepository;
import es.psc.smartport.repository.ManoJornadaRepository;
import es.psc.smartport.dto.EstimacionDto;
import es.psc.smartport.repository.MaquinariaRepository;
import es.psc.smartport.service.BuqueService;
import es.psc.smartport.service.EstimacionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class BuqueServiceImpl implements BuqueService {

  private final BuqueRepository buques;
  private final ManoJornadaRepository manos;
  private final DescargaJornadaRepository descargas;
  private final MaquinariaRepository maquinaria;
  private final InspeccionRepository inspecciones;
  private final EstimacionService estimacion;

  public BuqueServiceImpl(BuqueRepository buques, ManoJornadaRepository manos,
                          DescargaJornadaRepository descargas, MaquinariaRepository maquinaria,
                          InspeccionRepository inspecciones, EstimacionService estimacion) {
    this.buques = buques;
    this.manos = manos;
    this.descargas = descargas;
    this.maquinaria = maquinaria;
    this.inspecciones = inspecciones;
    this.estimacion = estimacion;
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
    return BuqueResponse.from(buques.save(b));
  }

  @Override
  @Transactional
  public BuqueResponse actualizar(Long id, BuqueRequest req) {
    Buque b = buques.findById(id).orElseThrow(() -> ApiException.notFound("Buque no encontrado"));
    aplicar(b, req, false);
    return BuqueResponse.from(buques.save(b));
  }

  @Override
  @Transactional
  public void eliminar(Long id) {
    if (!buques.existsById(id)) throw ApiException.notFound("Buque no encontrado");
    buques.deleteById(id);
  }

  @Override
  @Transactional
  public List<ManoJornadaDto> actualizarManos(Long buqueId, Integer jornada, ManosUpdateRequest req) {
    Buque b = buques.findById(buqueId).orElseThrow(() -> ApiException.notFound("Buque no encontrado"));
    List<ManoJornadaDto> result = new ArrayList<>();
    if (req.palas() != null) result.add(upsertMano(b, jornada, TipoMano.PALA, req.palas()));
    if (req.gruas() != null) result.add(upsertMano(b, jornada, TipoMano.GRUA, req.gruas()));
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

  @Override
  @Transactional(readOnly = true)
  public List<ResumenJornadaDto> resumen(Long buqueId) {
    if (!buques.existsById(buqueId)) throw ApiException.notFound("Buque no encontrado");
    // Agregamos por jornada (puede haber varias fechas por jornada).
    Map<Integer, double[]> porJornada = new LinkedHashMap<>();
    for (DescargaJornada d : descargas.findByBuqueIdOrderByJornadaAsc(buqueId)) {
      double[] acc = porJornada.computeIfAbsent(d.getJornada(), k -> new double[2]);
      if (d.getObjetivoTon() != null) acc[0] += d.getObjetivoTon();
      if (d.getRealTon() != null) acc[1] += d.getRealTon();
    }
    EstimacionDto est = estimacion.estimar(buqueId);
    return porJornada.entrySet().stream()
        .map(e -> new ResumenJornadaDto(e.getKey(), e.getValue()[0], e.getValue()[1]).conEstimacion(est))
        .toList();
  }

  @Override
  @Transactional
  public DescargaJornadaDto registrarDescarga(Long buqueId, DescargaJornadaRequest req) {
    Buque b = buques.findById(buqueId).orElseThrow(() -> ApiException.notFound("Buque no encontrado"));
    LocalDate fecha = req.fecha() != null ? req.fecha() : LocalDate.now();

    DescargaJornada d = descargas.findByBuqueIdAndFechaAndJornada(buqueId, fecha, req.jornada())
        .orElseGet(() -> {
          DescargaJornada nueva = new DescargaJornada();
          nueva.setBuque(b);
          nueva.setJornada(req.jornada());
          nueva.setFecha(fecha);
          return nueva;
        });
    if (req.objetivoTon() != null) d.setObjetivoTon(req.objetivoTon());
    if (req.realTon() != null) d.setRealTon(req.realTon());
    return DescargaJornadaDto.from(descargas.save(d));
  }

  /** Vuelca el request sobre la entidad. En update, los null no borran (salvo estado, que se ignora si null). */
  private void aplicar(Buque b, BuqueRequest req, boolean crear) {
    b.setNombre(req.nombre());
    b.setImo(req.imo());
    b.setBandera(req.bandera());
    b.setEslora(req.eslora());
    b.setManga(req.manga());
    b.setCalado(req.calado());
    b.setTipoCarga(req.tipoCarga());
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
