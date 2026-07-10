package es.psc.smartport.dto;

import jakarta.validation.constraints.NotBlank;

public record CampaRequest(
    @NotBlank(message = "El nombre es obligatorio") String nombre,
    String zona,
    Integer capacidad
) {}
