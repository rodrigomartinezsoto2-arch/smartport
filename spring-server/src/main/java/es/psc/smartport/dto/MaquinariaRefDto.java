package es.psc.smartport.dto;

import es.psc.smartport.model.Maquinaria;

/** Referencia ligera a una maquinaria ({id, codigo, nombre}). */
public record MaquinariaRefDto(Long id, String codigo, String nombre) {
  public static MaquinariaRefDto from(Maquinaria m) {
    return m == null ? null : new MaquinariaRefDto(m.getId(), m.getCodigo(), m.getNombre());
  }
}
