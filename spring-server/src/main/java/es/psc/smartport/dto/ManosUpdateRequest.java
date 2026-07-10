package es.psc.smartport.dto;

/**
 * Cuerpo de PUT /api/buques/{id}/manos/{jornada}.
 * Cualquiera de los dos puede ser null (solo se actualiza el que llegue),
 * igual que en el backend Node.
 */
public record ManosUpdateRequest(
    Integer palas,
    Integer gruas
) {}
