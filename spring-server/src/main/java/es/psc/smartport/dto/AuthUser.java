package es.psc.smartport.dto;

import es.psc.smartport.model.Rol;

/**
 * Principal ligero que el filtro JWT coloca en el SecurityContext a partir de
 * los claims del token. Accesible en los controllers vía @AuthenticationPrincipal.
 */
public record AuthUser(
    Long id,
    String email,
    String nombre,
    Rol rol
) {}
