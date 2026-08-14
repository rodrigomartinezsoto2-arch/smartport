package es.psc.smartport.dto;

import java.util.List;

/**
 * Material que queda en el muelle, por balance y no por medición.
 *
 * <pre>
 *   en muelle = descargado de los buques − retirado por los camiones
 * </pre>
 *
 * <p>Nadie pesa el montón del muelle. Lo que sí se conoce es lo que se descargó (partes
 * de jornada cerrados) y lo que se llevaron los camiones (diferencia de básculas), y la
 * resta de ambos es lo que sigue ahí. Por eso registrar la salida de un camión hace bajar
 * esta cifra de inmediato.
 *
 * @param materiales desglose por material, de mayor a menor
 * @param totalT     toneladas totales en muelle
 */
public record MuelleMaterialDto(
    List<Linea> materiales,
    double totalT
) {

  /**
   * @param material    material
   * @param descargadoT toneladas descargadas de los buques según los partes
   * @param retiradoT   toneladas que se han llevado los camiones
   * @param enMuelleT   lo que queda, nunca negativo
   */
  public record Linea(String material, double descargadoT, double retiradoT, double enMuelleT) {}
}
