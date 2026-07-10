package es.psc.smartport.dto;

import es.psc.smartport.model.Buque;

/** Referencia ligera a un buque ({id, nombre}). */
public record BuqueRefDto(Long id, String nombre) {
  public static BuqueRefDto from(Buque b) {
    return b == null ? null : new BuqueRefDto(b.getId(), b.getNombre());
  }
}
