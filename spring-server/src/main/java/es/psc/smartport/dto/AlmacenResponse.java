package es.psc.smartport.dto;

import es.psc.smartport.model.Almacen;

import java.time.OffsetDateTime;
import java.util.List;

public record AlmacenResponse(
    Long id,
    String nombre,
    String tipo,
    String ubicacion,
    OffsetDateTime creadoEn,
    List<AlmacenStockDto> stock
) {
  public static AlmacenResponse from(Almacen a) {
    return new AlmacenResponse(
        a.getId(), a.getNombre(), a.getTipo(), a.getUbicacion(), a.getCreadoEn(),
        a.getStock().stream().map(AlmacenStockDto::from).toList());
  }
}
