package es.psc.smartport.dto;

import es.psc.smartport.model.Alarma;
import es.psc.smartport.model.SeveridadAlarma;
import es.psc.smartport.model.TipoAlarma;

import java.time.OffsetDateTime;

/** Alarma completa, con estancia/maquinaria de origen desnormalizadas. */
public record AlarmaDto(
    Long id,
    String clave,
    TipoAlarma tipo,
    SeveridadAlarma severidad,
    String titulo,
    String descripcion,
    String origen,
    Long estanciaId,
    Long maquinariaId,
    Boolean reconocida,
    Boolean resuelta,
    OffsetDateTime creadoEn,
    OffsetDateTime actualizadaEn,
    EstanciaRefDto estancia,
    MaquinariaRefDto maquinaria
) {
  public static AlarmaDto from(Alarma a) {
    return new AlarmaDto(
        a.getId(), a.getClave(), a.getTipo(), a.getSeveridad(), a.getTitulo(),
        a.getDescripcion(), a.getOrigen(),
        a.getEstancia() != null ? a.getEstancia().getId() : null,
        a.getMaquinaria() != null ? a.getMaquinaria().getId() : null,
        a.getReconocida(), a.getResuelta(), a.getCreadoEn(), a.getActualizadaEn(),
        EstanciaRefDto.from(a.getEstancia()),
        MaquinariaRefDto.from(a.getMaquinaria()));
  }
}
