package es.psc.smartport.service;

import es.psc.smartport.dto.ObjetivoCalculoDto;

/** Cálculo del objetivo de toneladas de una jornada a partir del material y sus manos. */
public interface ObjetivoJornadaService {

  /**
   * Objetivo de una jornada de {@code material} trabajada con esas palas y grúas,
   * con el desglose de cómo se ha obtenido. Nunca lanza: si no hay base de la que
   * partir devuelve {@link ObjetivoCalculoDto#sinDatos(int, int)}.
   */
  ObjetivoCalculoDto calcular(String material, int palas, int gruas);

  /**
   * Recalcula {@code rendimiento_material} desde las jornadas ya cerradas. Es la misma
   * media histórica que pobló la tabla en la migración, reejecutable cuando se acumula
   * historia nueva.
   *
   * @return número de materiales escritos
   */
  int recalcularDesdeHistorico();
}
