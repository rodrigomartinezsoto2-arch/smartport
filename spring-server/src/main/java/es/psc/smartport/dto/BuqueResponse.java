package es.psc.smartport.dto;

import es.psc.smartport.model.Buque;
import es.psc.smartport.model.EstadoBuque;

import java.time.OffsetDateTime;
import java.util.List;

/** Representación de un buque para el listado (incluye sus manos, como el backend Node). */
public record BuqueResponse(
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
    List<ManoJornadaDto> manos
) {
  public static BuqueResponse from(Buque b) {
    return new BuqueResponse(
        b.getId(), b.getNombre(), b.getImo(), b.getBandera(),
        b.getEslora(), b.getManga(), b.getCalado(), b.getTipoCarga(),
        b.getEstado(), b.getJornadasDiarias(), b.getEtaInicio(), b.getEtaFin(),
        b.getMuelle(), b.getCreadoEn(),
        b.getManos().stream().map(ManoJornadaDto::from).toList());
  }
}
