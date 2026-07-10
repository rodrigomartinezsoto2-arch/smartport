package es.psc.smartport.dto;

import es.psc.smartport.model.AlmacenStock;

/** Línea de stock de un almacén, con el material desnormalizado para el front. */
public record AlmacenStockDto(
    Long id,
    Long materialId,
    String material,
    String unidad,
    Double cantidad,
    Double minimo
) {
  public static AlmacenStockDto from(AlmacenStock s) {
    var m = s.getMaterial();
    return new AlmacenStockDto(
        s.getId(),
        m != null ? m.getId() : null,
        m != null ? m.getNombre() : null,
        m != null ? m.getUnidad() : null,
        s.getCantidad(),
        s.getMinimo());
  }
}
