package es.psc.smartport.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Salidas de material por camión, repartidas por franja horaria.
 *
 * <p>Cada serie es un material y sus cuatro valores son las toneladas que salieron en
 * cada franja del día. Sale de estancias ya cerradas en las que el camión pesó más al
 * salir que al entrar: esa diferencia es, literalmente, lo que se llevó.
 *
 * @param fecha   día al que corresponden los datos
 * @param franjas etiquetas de las franjas, en orden de trabajo
 * @param series  una por material presente ese día
 * @param totalT  toneladas salidas en total
 * @param camiones número de camiones que salieron cargados
 */
public record SalidasMaterialDto(
    LocalDate fecha,
    List<String> franjas,
    List<Serie> series,
    double totalT,
    int camiones
) {

  /**
   * @param material  material que salió
   * @param clientes  clientes que se lo llevaron, para el tooltip
   * @param toneladas toneladas por franja, en el mismo orden que {@code franjas}
   */
  public record Serie(String material, List<String> clientes, List<Double> toneladas) {}
}
