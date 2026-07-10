package es.psc.smartport.dto;

import es.psc.smartport.model.ManoJornada;
import es.psc.smartport.model.TipoMano;

import java.time.OffsetDateTime;

public record ManoJornadaDto(
    Long id,
    Integer jornada,
    TipoMano tipo,
    Integer cantidad,
    OffsetDateTime fecha
) {
  public static ManoJornadaDto from(ManoJornada m) {
    return new ManoJornadaDto(m.getId(), m.getJornada(), m.getTipo(), m.getCantidad(), m.getFecha());
  }
}
