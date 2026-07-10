package es.psc.smartport.dto;

import es.psc.smartport.model.Maquinaria;

import java.time.OffsetDateTime;
import java.util.List;

/** Detalle de maquinaria (GET /api/maquinaria/{id}) con sus últimas intervenciones. */
public record MaquinariaDetalleResponse(
    Long id,
    String codigo,
    String nombre,
    String tipo,
    String ubicacion,
    String fabricante,
    String modelo,
    Integer anioFab,
    Double horometro,
    OffsetDateTime ultimaRevision,
    OffsetDateTime creadoEn,
    BuqueRefDto buque,
    List<IntervencionResponse> intervenciones
) {
  public static MaquinariaDetalleResponse of(Maquinaria m, List<IntervencionResponse> intervenciones) {
    return new MaquinariaDetalleResponse(
        m.getId(), m.getCodigo(), m.getNombre(), m.getTipo(), m.getUbicacion(),
        m.getFabricante(), m.getModelo(), m.getAnioFab(), m.getHorometro(),
        m.getUltimaRevision(), m.getCreadoEn(), BuqueRefDto.from(m.getBuque()),
        intervenciones);
  }
}
