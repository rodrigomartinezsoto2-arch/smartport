package es.psc.smartport.service.impl;

import es.psc.smartport.dto.EstimacionDto;
import es.psc.smartport.model.Buque;
import es.psc.smartport.model.DescargaJornada;
import es.psc.smartport.repository.BuqueRepository;
import es.psc.smartport.repository.DescargaJornadaRepository;
import es.psc.smartport.repository.ManoJornadaRepository;
import es.psc.smartport.service.EstimacionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Estimador de jornadas por rendimiento histórico. NO es machine learning: es una
 * media histórica de t/mano·jornada.
 *
 * <ul>
 *   <li>ritmo(M) = SUM(real_ton) / SUM(manos) sobre el histórico de buques del
 *       material M. Si M no tiene histórico, usa el global (base = GLOBAL).</li>
 *   <li>pendiente = SUM(objetivo_ton) − SUM(real_ton) del propio buque.</li>
 *   <li>manos = manos de la última jornada asignada al buque.</li>
 *   <li>jornadasEstimadas = ceil(pendiente / (ritmo × manos)).</li>
 *   <li>objetivoSugerido = pendiente / jornadasEstimadas.</li>
 * </ul>
 *
 * Sin histórico, manos = 0 o pendiente ≤ 0 → estimación vacía (nunca /0 ni excepción).
 */
@Service
public class EstimacionServiceImpl implements EstimacionService {

  private final BuqueRepository buques;
  private final DescargaJornadaRepository descargas;
  private final ManoJornadaRepository manos;

  public EstimacionServiceImpl(BuqueRepository buques, DescargaJornadaRepository descargas,
                               ManoJornadaRepository manos) {
    this.buques = buques;
    this.descargas = descargas;
    this.manos = manos;
  }

  @Override
  @Transactional(readOnly = true)
  public EstimacionDto estimar(Long buqueId) {
    Buque buque = buques.findById(buqueId).orElse(null);
    if (buque == null) {
      return EstimacionDto.vacia();
    }

    long numManos = manos.manosUltimaJornada(buqueId);
    double pendiente = pendiente(buqueId);

    Ritmo ritmo = calcularRitmo(buque.getTipoCarga());
    if (ritmo == null || numManos <= 0 || pendiente <= 0) {
      return EstimacionDto.vacia();
    }

    int jornadasEstimadas = (int) Math.ceil(pendiente / (ritmo.valor * numManos));
    double objetivoSugerido = pendiente / jornadasEstimadas;
    return new EstimacionDto(ritmo.valor, ritmo.base, jornadasEstimadas, objetivoSugerido);
  }

  /** Toneladas pendientes = objetivo total − real descargado, nunca negativas. */
  private double pendiente(Long buqueId) {
    double objetivo = 0, real = 0;
    for (DescargaJornada d : descargas.findByBuqueIdOrderByJornadaAsc(buqueId)) {
      if (d.getObjetivoTon() != null) objetivo += d.getObjetivoTon();
      if (d.getRealTon() != null) real += d.getRealTon();
    }
    return Math.max(0, objetivo - real);
  }

  /** Ritmo del material si tiene histórico; si no, el global. null si no hay ninguno. */
  private Ritmo calcularRitmo(String material) {
    double totalReal = 0, totalManos = 0;
    Double ritmoMaterial = null;
    for (Object[] fila : descargas.ritmoPorMaterial()) {
      String mat = (String) fila[0];
      double sumReal = ((Number) fila[1]).doubleValue();
      double sumManos = ((Number) fila[2]).doubleValue();
      totalReal += sumReal;
      totalManos += sumManos;
      if (material != null && material.equalsIgnoreCase(mat) && sumManos > 0) {
        ritmoMaterial = sumReal / sumManos;
      }
    }
    if (ritmoMaterial != null && ritmoMaterial > 0) {
      return new Ritmo(ritmoMaterial, "MATERIAL");
    }
    if (totalManos > 0) {
      return new Ritmo(totalReal / totalManos, "GLOBAL");
    }
    return null; // sin histórico en absoluto
  }

  private record Ritmo(double valor, String base) {
  }
}
