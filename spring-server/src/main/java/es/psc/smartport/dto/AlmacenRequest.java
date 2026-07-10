package es.psc.smartport.dto;

import jakarta.validation.constraints.NotBlank;

public record AlmacenRequest(
    @NotBlank(message = "El nombre es obligatorio") String nombre,
    @NotBlank(message = "El tipo es obligatorio") String tipo,
    String ubicacion
) {}
