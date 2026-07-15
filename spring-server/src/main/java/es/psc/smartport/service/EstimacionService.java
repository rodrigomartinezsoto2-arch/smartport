package es.psc.smartport.service;

import es.psc.smartport.dto.EstimacionDto;

/** Estimador de jornadas por rendimiento histórico (media histórica). */
public interface EstimacionService {

  /**
   * Estima las jornadas necesarias para terminar la descarga pendiente de un buque
   * a partir del ritmo histórico (t/mano·jornada) de su material. Devuelve
   * {@link EstimacionDto#vacia()} si no hay estimación posible.
   */
  EstimacionDto estimar(Long buqueId);
}
