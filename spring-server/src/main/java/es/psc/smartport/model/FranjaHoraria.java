package es.psc.smartport.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Franja de 6 h en la que se trabaja una jornada (tipo enum nativo {@code franja_horaria}).
 *
 * <p>Con 3 jornadas/día se usan las tres primeras (06:00–00:00); con 4, también
 * {@link #MADRUGADA}. El orden del enum ES el orden de trabajo dentro del día.
 *
 * <p>Ojo con el día natural: la jornada de madrugada de la fecha operativa D se trabaja
 * de hecho entre las 00:00 y las 06:00 de D+1, y la de noche termina a las 00:00 de D+1.
 * Por eso cada franja lleva su desplazamiento de días además de la hora.
 */
public enum FranjaHoraria {

  MANANA(LocalTime.of(6, 0), LocalTime.of(12, 0), 0, 0),
  TARDE(LocalTime.of(12, 0), LocalTime.of(18, 0), 0, 0),
  NOCHE(LocalTime.of(18, 0), LocalTime.MIDNIGHT, 0, 1),
  MADRUGADA(LocalTime.MIDNIGHT, LocalTime.of(6, 0), 1, 1);

  /** Franjas en orden de trabajo. El índice 0 es la primera del día. */
  private static final FranjaHoraria[] ORDEN = values();

  private final LocalTime horaInicio;
  private final LocalTime horaFin;
  private final int diasInicio;
  private final int diasFin;

  FranjaHoraria(LocalTime horaInicio, LocalTime horaFin, int diasInicio, int diasFin) {
    this.horaInicio = horaInicio;
    this.horaFin = horaFin;
    this.diasInicio = diasInicio;
    this.diasFin = diasFin;
  }

  public LocalTime getHoraInicio() {
    return horaInicio;
  }

  public LocalTime getHoraFin() {
    return horaFin;
  }

  /** Momento en que empieza esta franja para la fecha operativa dada. */
  public LocalDateTime inicioEn(LocalDate fecha) {
    return fecha.plusDays(diasInicio).atTime(horaInicio);
  }

  /** Momento en que termina esta franja para la fecha operativa dada. */
  public LocalDateTime finEn(LocalDate fecha) {
    return fecha.plusDays(diasFin).atTime(horaFin);
  }

  /** Índice de trabajo dentro del día, empezando en 0. */
  public int indice() {
    return ordinal();
  }

  /** Franja que ocupa la posición {@code i} del día (0-based), acotada al rango válido. */
  public static FranjaHoraria porIndice(int i) {
    return ORDEN[Math.floorMod(i, ORDEN.length)];
  }

  /**
   * Franja que está corriendo a esa hora. Siempre devuelve una: las cuatro franjas
   * cubren el día entero, aunque con 3 jornadas/día la de madrugada no se trabaje.
   */
  public static FranjaHoraria de(LocalTime hora) {
    if (hora.isBefore(LocalTime.of(6, 0))) return MADRUGADA;
    if (hora.isBefore(LocalTime.of(12, 0))) return MANANA;
    if (hora.isBefore(LocalTime.of(18, 0))) return TARDE;
    return NOCHE;
  }

  /** Etiqueta para la UI, del tipo {@code 06:00–12:00}. */
  public String rango() {
    return String.format("%02d:00–%02d:00", horaInicio.getHour(),
        horaFin.equals(LocalTime.MIDNIGHT) ? 24 : horaFin.getHour());
  }
}
