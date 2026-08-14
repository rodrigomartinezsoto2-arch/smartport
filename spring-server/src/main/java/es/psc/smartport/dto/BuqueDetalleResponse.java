package es.psc.smartport.dto;

import es.psc.smartport.model.Buque;
import es.psc.smartport.model.EstadoBuque;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Detalle de un buque (GET /api/buques/{id}). Incluye la plantilla de manos y las
 * jornadas, además de las dos fechas de fin: la planificada al alta y la proyectada
 * con el ritmo real (nula mientras no se cierre ninguna jornada).
 *
 * <p>Los campos {@code maquinaria} e {@code inspecciones} se rellenan en el service
 * (módulo Maquinaria, Fase 5); pueden venir vacíos si aún no hay datos.
 */
public record BuqueDetalleResponse(
    Long id,
    String nombre,
    String imo,
    String tipoCarga,
    Double totalTon,
    EstadoBuque estado,
    Integer jornadasDiarias,
    OffsetDateTime etaInicio,
    OffsetDateTime etaFin,
    OffsetDateTime fechaInicioDescarga,
    OffsetDateTime finPrevisto,
    OffsetDateTime finProyectado,
    String muelle,
    OffsetDateTime creadoEn,
    List<ManoJornadaDto> manos,
    List<JornadaDto> jornadas,
    List<MaquinariaResumenDto> maquinaria,
    List<InspeccionResponse> inspecciones
) {
  public static BuqueDetalleResponse of(Buque b,
                                        List<MaquinariaResumenDto> maquinaria,
                                        List<InspeccionResponse> inspecciones) {
    return new BuqueDetalleResponse(
        b.getId(), b.getNombre(), b.getImo(), b.getTipoCarga(), b.getTotalTon(),
        b.getEstado(), b.getJornadasDiarias(), b.getEtaInicio(), b.getEtaFin(),
        b.getFechaInicioDescarga(), b.getFinPrevisto(), b.getFinProyectado(),
        b.getMuelle(), b.getCreadoEn(),
        b.getManos().stream().map(ManoJornadaDto::from).toList(),
        b.getJornadas().stream().map(JornadaDto::from).toList(),
        maquinaria,
        inspecciones);
  }
}
