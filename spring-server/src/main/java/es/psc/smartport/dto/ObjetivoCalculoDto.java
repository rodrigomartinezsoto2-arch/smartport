package es.psc.smartport.dto;

/**
 * Objetivo de una jornada con el desglose completo de cómo ha salido.
 *
 * <p>El desglose no es adorno: el objetivo es lo único que se muestra durante el turno
 * (no hay medición real hasta el cierre), así que quien lo mira tiene que poder ver de
 * dónde sale. Además permite al front recalcularlo en vivo al mover los steppers sin
 * pedir nada al servidor.
 *
 * <pre>
 *   objetivo = tJornadaBase × factorManos
 *   factorManos = capacidad(manos) / capacidad(manosReferencia)
 * </pre>
 *
 * @param objetivoT        toneladas objetivo de la jornada
 * @param tJornadaBase     rendimiento base del material
 * @param material         material cuyo rendimiento se ha usado (null si se usó el global)
 * @param palas            palas de esta jornada
 * @param gruas            grúas de esta jornada
 * @param palasReferencia  palas con las que se midió la base
 * @param gruasReferencia  grúas con las que se midió la base
 * @param manos            cuadrilla de esta jornada (palas + grúas)
 * @param manosReferencia  cuadrilla con la que se midió la base
 * @param factorManos      escala de la cuadrilla frente a la de referencia
 * @param estimado         true si el material no tiene histórico y la base es prestada
 * @param fuente           HISTORICO · MANUAL · GLOBAL (media de otros materiales) · SIN_DATOS
 * @param nMuestras        jornadas históricas detrás de la base
 */
public record ObjetivoCalculoDto(
    Double objetivoT,
    Double tJornadaBase,
    String material,
    Integer palas,
    Integer gruas,
    Integer palasReferencia,
    Integer gruasReferencia,
    Integer manos,
    Integer manosReferencia,
    Double factorManos,
    boolean estimado,
    String fuente,
    Integer nMuestras
) {

  /** No hay forma de calcular objetivo: ni histórico del material ni global. */
  public static ObjetivoCalculoDto sinDatos(int palas, int gruas) {
    return new ObjetivoCalculoDto(null, null, null, palas, gruas, null, null,
        palas + gruas, null, null, true, "SIN_DATOS", 0);
  }
}
