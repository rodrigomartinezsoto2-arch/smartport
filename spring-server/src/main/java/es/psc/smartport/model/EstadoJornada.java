package es.psc.smartport.model;

/**
 * Estado de una jornada (tipo enum nativo PostgreSQL {@code estado_jornada}).
 *
 * <p>Solo {@link #CERRADA} tiene toneladas reales: son las únicas que aportan ritmo
 * real y, por tanto, las únicas que mueven el fin proyectado.
 */
public enum EstadoJornada {
  /** Planificada con su objetivo, aún no trabajada. */
  PLANIFICADA,
  /** Su franja es la de ahora mismo. Sigue sin haber toneladas medidas. */
  EN_CURSO,
  /** Alguien ha introducido las toneladas reales y ha cerrado la jornada. */
  CERRADA
}
