package es.psc.smartport.dto;

import es.psc.smartport.model.Rol;
import es.psc.smartport.model.Usuario;

/**
 * Representación pública de un usuario (nunca se expone la entidad ni el hash).
 * Coincide con el shape que devuelve el backend Node: {id, email, nombre, rol, activo}.
 */
public record UsuarioResponse(
    Long id,
    String email,
    String nombre,
    Rol rol,
    Boolean activo
) {
  public static UsuarioResponse from(Usuario u) {
    return new UsuarioResponse(u.getId(), u.getEmail(), u.getNombre(), u.getRol(), u.getActivo());
  }
}
