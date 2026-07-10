package es.psc.smartport.dto;

import es.psc.smartport.model.Resolucion;

import java.time.OffsetDateTime;

public record ResolucionDto(
    Long id,
    String tecnico,
    OffsetDateTime fecha,
    String notas,
    UsuarioRefDto usuario
) {
  public static ResolucionDto from(Resolucion r) {
    if (r == null) return null;
    return new ResolucionDto(r.getId(), r.getTecnico(), r.getFecha(), r.getNotas(),
        UsuarioRefDto.from(r.getUsuario()));
  }
}
