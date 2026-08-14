package es.psc.smartport.dto;

import es.psc.smartport.model.Jornada;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;

/**
 * Una jornada de descarga tal y como la ve el front.
 *
 * <p>{@code realT} y {@code cumplimientoPct} son null mientras la jornada no está
 * cerrada — durante el turno no existe el dato — y {@code desglose} explica de dónde
 * sale el objetivo, que es lo único que sí existe.
 */
public record JornadaDto(
    Long id,
    Integer numero,
    LocalDate fecha,
    String franja,
    String rango,
    LocalDateTime inicio,
    LocalDateTime fin,
    Integer palas,
    Integer gruas,
    /** true si las manos las declaró una persona; false si vienen de la plantilla. */
    boolean manosFijadas,
    Double objetivoT,
    Double realT,
    String estado,
    Double cumplimientoPct,
    OffsetDateTime cerradaEn,
    String cerradaPor,
    /** Relevo dejado por escrito al cerrar, para el turno siguiente. */
    String nota,
    ObjetivoCalculoDto desglose
) {

  public static JornadaDto from(Jornada j) {
    return from(j, null);
  }

  public static JornadaDto from(Jornada j, ObjetivoCalculoDto desglose) {
    return new JornadaDto(
        j.getId(), j.getNumero(), j.getFecha(),
        j.getFranjaHoraria().name(), j.getFranjaHoraria().rango(),
        j.inicio(), j.fin(),
        j.getPalas(), j.getGruas(), j.isManosFijadas(),
        j.getObjetivoT(), j.getRealT(),
        j.getEstado().name(), j.cumplimientoPct(),
        j.getCerradaEn(),
        j.getCerradaPor() != null ? j.getCerradaPor().getNombre() : null,
        j.getNota(),
        desglose);
  }
}
