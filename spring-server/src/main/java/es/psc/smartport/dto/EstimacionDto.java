package es.psc.smartport.dto;

/**
 * Estimación de jornadas por rendimiento histórico (media histórica, no ML).
 * Todos los campos son null cuando no hay estimación disponible
 * (sin histórico, sin manos asignadas o sin toneladas pendientes).
 *
 * @param ritmoPorMano              t/mano·jornada del histórico usado
 * @param base                      MATERIAL (histórico del propio material) o GLOBAL (fallback)
 * @param jornadasEstimadas         ceil(pendiente / (ritmo × manos))
 * @param objetivoSugeridoPorJornada pendiente / jornadasEstimadas
 */
public record EstimacionDto(
    Double ritmoPorMano,
    String base,
    Integer jornadasEstimadas,
    Double objetivoSugeridoPorJornada
) {
  /** Estimación no disponible: todos los campos a null. */
  public static EstimacionDto vacia() {
    return new EstimacionDto(null, null, null, null);
  }
}
