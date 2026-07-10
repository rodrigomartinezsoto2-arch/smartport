package es.psc.smartport.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record InspeccionZonaRequest(
    @NotBlank(message = "La zona es obligatoria") String zona,
    List<String> partes,
    String severidad,
    String hora,
    String notas,
    Long maquinariaId
) {}
