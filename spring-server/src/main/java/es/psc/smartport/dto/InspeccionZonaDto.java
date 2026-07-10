package es.psc.smartport.dto;

import es.psc.smartport.model.EstadoDano;
import es.psc.smartport.model.InspeccionZona;
import es.psc.smartport.model.SeveridadDano;

import java.util.List;

public record InspeccionZonaDto(
    Long id,
    String zona,
    List<String> partes,
    SeveridadDano severidad,
    EstadoDano estado,
    String hora,
    String notas,
    MaquinariaRefDto maquinaria,
    ResolucionDto resolucion
) {
  public static InspeccionZonaDto from(InspeccionZona z) {
    return new InspeccionZonaDto(
        z.getId(), z.getZona(), z.getPartes(), z.getSeveridad(), z.getEstado(),
        z.getHora(), z.getNotas(),
        MaquinariaRefDto.from(z.getMaquinaria()),
        ResolucionDto.from(z.getResolucion()));
  }
}
