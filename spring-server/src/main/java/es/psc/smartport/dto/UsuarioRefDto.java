package es.psc.smartport.dto;

import es.psc.smartport.model.Usuario;

/** Referencia ligera a un usuario ({id, nombre}) para anidar en otras respuestas. */
public record UsuarioRefDto(Long id, String nombre) {
  public static UsuarioRefDto from(Usuario u) {
    return u == null ? null : new UsuarioRefDto(u.getId(), u.getNombre());
  }
}
