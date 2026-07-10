package es.psc.smartport.dto;

import es.psc.smartport.model.DescargaJornada;

import java.time.LocalDate;

public record DescargaJornadaDto(
    Long id,
    Integer jornada,
    LocalDate fecha,
    Double objetivoTon,
    Double realTon
) {
  public static DescargaJornadaDto from(DescargaJornada d) {
    return new DescargaJornadaDto(d.getId(), d.getJornada(), d.getFecha(), d.getObjetivoTon(), d.getRealTon());
  }
}
