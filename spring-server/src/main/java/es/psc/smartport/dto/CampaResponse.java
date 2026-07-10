package es.psc.smartport.dto;

import es.psc.smartport.model.Campa;

import java.time.OffsetDateTime;
import java.util.List;

public record CampaResponse(
    Long id,
    String nombre,
    String zona,
    Integer capacidad,
    OffsetDateTime creadoEn,
    List<CampaStockDto> stock
) {
  public static CampaResponse from(Campa c) {
    return new CampaResponse(
        c.getId(), c.getNombre(), c.getZona(), c.getCapacidad(), c.getCreadoEn(),
        c.getStock().stream().map(CampaStockDto::from).toList());
  }
}
