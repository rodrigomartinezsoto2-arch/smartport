package es.psc.smartport.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;

public record IntervencionRequest(
    @NotNull(message = "maquinariaId es obligatorio") Long maquinariaId,
    @NotBlank(message = "El tipo es obligatorio") String tipo,
    String descripcion,
    String horaInicio,
    String horaFin,
    Integer duracionMin,
    Double horasMaq,
    OffsetDateTime fecha
) {}
