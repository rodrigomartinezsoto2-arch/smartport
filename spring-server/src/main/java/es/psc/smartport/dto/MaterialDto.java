package es.psc.smartport.dto;

import es.psc.smartport.model.Material;

/** Material del catálogo. */
public record MaterialDto(
    Long id,
    String nombre,
    String unidad,
    Double stockMinimo
) {
  public static MaterialDto from(Material m) {
    return m == null ? null : new MaterialDto(m.getId(), m.getNombre(), m.getUnidad(), m.getStockMinimo());
  }
}
