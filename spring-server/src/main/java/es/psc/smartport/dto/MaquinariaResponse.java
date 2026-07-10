package es.psc.smartport.dto;

import es.psc.smartport.model.Maquinaria;

import java.time.OffsetDateTime;

public record MaquinariaResponse(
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
    BuqueRefDto buque
) {
  public static MaquinariaResponse from(Maquinaria m) {
    return new MaquinariaResponse(
        m.getId(), m.getCodigo(), m.getNombre(), m.getTipo(), m.getUbicacion(),
        m.getFabricante(), m.getModelo(), m.getAnioFab(), m.getHorometro(),
        m.getUltimaRevision(), m.getCreadoEn(), BuqueRefDto.from(m.getBuque()));
  }
}
