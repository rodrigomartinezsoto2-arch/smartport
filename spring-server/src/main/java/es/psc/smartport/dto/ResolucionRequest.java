package es.psc.smartport.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.OffsetDateTime;

/** Cuerpo de POST /api/inspecciones/zonas/{zonaId}/resolver. */
public record ResolucionRequest(
    @NotBlank(message = "El técnico es obligatorio") String tecnico,
    OffsetDateTime fecha,
    String notas
) {}
