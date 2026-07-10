package es.psc.smartport.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.OffsetDateTime;

public record MaquinariaRequest(
    Long buqueId,
    @NotBlank(message = "El código es obligatorio") String codigo,
    @NotBlank(message = "El nombre es obligatorio") String nombre,
    @NotBlank(message = "El tipo es obligatorio") String tipo,
    String ubicacion,
    String fabricante,
    String modelo,
    Integer anioFab,
    Double horometro,
    OffsetDateTime ultimaRevision
) {}
