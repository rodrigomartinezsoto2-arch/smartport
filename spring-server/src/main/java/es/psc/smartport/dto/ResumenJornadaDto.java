package es.psc.smartport.dto;

/**
 * Fila del resumen del dashboard: objetivo vs real de toneladas por jornada.
 * Se construye a partir de descarga_jornada.
 *
 * <p>Se extiende con los campos del estimador de jornadas (opcionales, null cuando
 * no hay estimación). Son los mismos para todas las filas del buque — el estimador
 * es por buque, no por jornada — pero se repiten para no romper el contrato del
 * endpoint, que sigue devolviendo un array de estas filas.
 */
public record ResumenJornadaDto(
    Integer jornada,
    Double objetivoTon,
    Double realTon,
    // ── estimador (Bloque B) ──
    Double ritmoPorMano,
    String base,
    Integer jornadasEstimadas,
    Double objetivoSugeridoPorJornada
) {
  /** Constructor de compatibilidad: fila sin estimación. */
  public ResumenJornadaDto(Integer jornada, Double objetivoTon, Double realTon) {
    this(jornada, objetivoTon, realTon, null, null, null, null);
  }

  /** Añade la estimación (misma para todas las filas) a esta fila. */
  public ResumenJornadaDto conEstimacion(EstimacionDto e) {
    return new ResumenJornadaDto(jornada, objetivoTon, realTon,
        e.ritmoPorMano(), e.base(), e.jornadasEstimadas(), e.objetivoSugeridoPorJornada());
  }
}
