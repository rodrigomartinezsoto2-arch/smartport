package es.psc.smartport.dto;

import es.psc.smartport.model.Inspeccion;

import java.time.OffsetDateTime;
import java.util.List;

public record InspeccionResponse(
    Long id,
    BuqueRefDto buque,
    UsuarioRefDto usuario,
    String titulo,
    OffsetDateTime fecha,
    List<InspeccionZonaDto> zonas
) {
  public static InspeccionResponse from(Inspeccion i) {
    return new InspeccionResponse(
        i.getId(), BuqueRefDto.from(i.getBuque()), UsuarioRefDto.from(i.getUsuario()),
        i.getTitulo(), i.getFecha(),
        i.getZonas().stream().map(InspeccionZonaDto::from).toList());
  }
}
