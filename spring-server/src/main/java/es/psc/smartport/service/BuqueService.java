package es.psc.smartport.service;

import es.psc.smartport.dto.BuqueDetalleResponse;
import es.psc.smartport.dto.BuqueRequest;
import es.psc.smartport.dto.BuqueResponse;
import es.psc.smartport.dto.DescargaJornadaDto;
import es.psc.smartport.dto.DescargaJornadaRequest;
import es.psc.smartport.dto.ManoJornadaDto;
import es.psc.smartport.dto.ManosUpdateRequest;
import es.psc.smartport.dto.ResumenJornadaDto;

import java.util.List;

public interface BuqueService {

  List<BuqueResponse> listar();

  BuqueDetalleResponse obtener(Long id);

  BuqueResponse crear(BuqueRequest req);

  BuqueResponse actualizar(Long id, BuqueRequest req);

  void eliminar(Long id);

  /** Upsert de las manos (palas/grúas) de una jornada concreta. */
  List<ManoJornadaDto> actualizarManos(Long buqueId, Integer jornada, ManosUpdateRequest req);

  /** Resumen del dashboard: objetivo vs real de toneladas por jornada. */
  List<ResumenJornadaDto> resumen(Long buqueId);

  /** Upsert de una fila de descarga (por buque + fecha + jornada). */
  DescargaJornadaDto registrarDescarga(Long buqueId, DescargaJornadaRequest req);
}
