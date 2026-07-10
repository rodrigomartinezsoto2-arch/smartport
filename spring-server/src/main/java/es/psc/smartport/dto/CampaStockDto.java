package es.psc.smartport.dto;

import es.psc.smartport.model.CampaStock;

/** Línea de stock de una campa, con el material desnormalizado para el front. */
public record CampaStockDto(
    Long id,
    Long materialId,
    String material,
    String unidad,
    Double cantidad
) {
  public static CampaStockDto from(CampaStock s) {
    var m = s.getMaterial();
    return new CampaStockDto(
        s.getId(),
        m != null ? m.getId() : null,
        m != null ? m.getNombre() : null,
        m != null ? m.getUnidad() : null,
        s.getCantidad());
  }
}
