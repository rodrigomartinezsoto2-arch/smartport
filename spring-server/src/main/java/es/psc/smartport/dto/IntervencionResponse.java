package es.psc.smartport.dto;

import es.psc.smartport.model.Intervencion;

import java.time.OffsetDateTime;

public record IntervencionResponse(
    Long id,
    MaquinariaRefDto maquinaria,
    UsuarioRefDto usuario,
    String tipo,
    String descripcion,
    String horaInicio,
    String horaFin,
    Integer duracionMin,
    Double horasMaq,
    OffsetDateTime fecha
) {
  public static IntervencionResponse from(Intervencion i) {
    return new IntervencionResponse(
        i.getId(),
        MaquinariaRefDto.from(i.getMaquinaria()),
        UsuarioRefDto.from(i.getUsuario()),
        i.getTipo(), i.getDescripcion(), i.getHoraInicio(), i.getHoraFin(),
        i.getDuracionMin(), i.getHorasMaq(), i.getFecha());
  }
}
