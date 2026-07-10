package es.psc.smartport.service.impl;

import es.psc.smartport.dto.AlarmaDto;
import es.psc.smartport.dto.AlarmaResumenDto;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Alarma;
import es.psc.smartport.model.SeveridadAlarma;
import es.psc.smartport.repository.AlarmaRepository;
import es.psc.smartport.service.AlarmaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class AlarmaServiceImpl implements AlarmaService {

  private final AlarmaRepository alarmas;

  public AlarmaServiceImpl(AlarmaRepository alarmas) {
    this.alarmas = alarmas;
  }

  @Override
  @Transactional(readOnly = true)
  public List<AlarmaDto> listar(boolean incluirResueltas) {
    List<Alarma> lista = incluirResueltas
        ? alarmas.findAllByOrderBySeveridadDescCreadoEnDesc()
        : alarmas.findByResueltaFalseOrderBySeveridadDescCreadoEnDesc();
    return lista.stream().map(AlarmaDto::from).toList();
  }

  @Override
  @Transactional(readOnly = true)
  public AlarmaResumenDto resumen() {
    Map<SeveridadAlarma, Long> conteo = new EnumMap<>(SeveridadAlarma.class);
    for (Object[] fila : alarmas.contarActivasPorSeveridad()) {
      conteo.put((SeveridadAlarma) fila[0], (Long) fila[1]);
    }
    long baja = conteo.getOrDefault(SeveridadAlarma.BAJA, 0L);
    long media = conteo.getOrDefault(SeveridadAlarma.MEDIA, 0L);
    long alta = conteo.getOrDefault(SeveridadAlarma.ALTA, 0L);
    long critica = conteo.getOrDefault(SeveridadAlarma.CRITICA, 0L);
    return new AlarmaResumenDto(baja, media, alta, critica, baja + media + alta + critica);
  }

  @Override
  @Transactional
  public AlarmaDto reconocer(Long id) {
    Alarma a = buscar(id);
    a.setReconocida(true);
    return AlarmaDto.from(alarmas.save(a));
  }

  @Override
  @Transactional
  public AlarmaDto resolver(Long id) {
    Alarma a = buscar(id);
    a.setResuelta(true);
    a.setReconocida(true);
    return AlarmaDto.from(alarmas.save(a));
  }

  private Alarma buscar(Long id) {
    return alarmas.findById(id).orElseThrow(() -> ApiException.notFound("Alarma no encontrada"));
  }
}
