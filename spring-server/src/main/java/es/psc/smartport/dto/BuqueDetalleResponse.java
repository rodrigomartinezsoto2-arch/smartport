package es.psc.smartport.dto;

import es.psc.smartport.model.Buque;
import es.psc.smartport.model.EstadoBuque;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Detalle de un buque (GET /api/buques/{id}). Incluye manos y descargas.
 * Los campos {@code maquinaria} e {@code inspecciones} se rellenan en el service
 * (módulo Maquinaria, Fase 5); pueden venir vacíos si aún no hay datos.
 */
public record BuqueDetalleResponse(
    Long id,
    String nombre,
    String imo,
    String bandera,
    Double eslora,
    Double manga,
    Double calado,
    String tipoCarga,
    EstadoBuque estado,
    Integer jornadasDiarias,
    OffsetDateTime etaInicio,
    OffsetDateTime etaFin,
    String muelle,
    OffsetDateTime creadoEn,
    List<ManoJornadaDto> manos,
    List<DescargaJornadaDto> descargas,
    List<MaquinariaResumenDto> maquinaria,
    List<InspeccionResponse> inspecciones
) {
  public static BuqueDetalleResponse of(Buque b,
                                        List<MaquinariaResumenDto> maquinaria,
                                        List<InspeccionResponse> inspecciones) {
    return new BuqueDetalleResponse(
        b.getId(), b.getNombre(), b.getImo(), b.getBandera(),
        b.getEslora(), b.getManga(), b.getCalado(), b.getTipoCarga(),
        b.getEstado(), b.getJornadasDiarias(), b.getEtaInicio(), b.getEtaFin(),
        b.getMuelle(), b.getCreadoEn(),
        b.getManos().stream().map(ManoJornadaDto::from).toList(),
        b.getDescargas().stream().map(DescargaJornadaDto::from).toList(),
        maquinaria,
        inspecciones);
  }
}
