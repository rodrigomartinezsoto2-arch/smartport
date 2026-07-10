package es.psc.smartport.dto;

import es.psc.smartport.model.Maquinaria;

/** Resumen de maquinaria para anidar en el detalle de un buque. */
public record MaquinariaResumenDto(
    Long id,
    String codigo,
    String nombre,
    String tipo,
    String ubicacion,
    Double horometro,
    Long buqueId
) {
  public static MaquinariaResumenDto from(Maquinaria m) {
    return new MaquinariaResumenDto(
        m.getId(), m.getCodigo(), m.getNombre(), m.getTipo(), m.getUbicacion(),
        m.getHorometro(), m.getBuque() != null ? m.getBuque().getId() : null);
  }
}
