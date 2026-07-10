package es.psc.smartport.dto;

import jakarta.validation.constraints.NotBlank;

public record MaterialRequest(
    @NotBlank(message = "El nombre del material es obligatorio") String nombre,
    String unidad,
    Double stockMinimo
) {}
