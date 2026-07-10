package es.psc.smartport.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record InspeccionRequest(
    @NotNull(message = "buqueId es obligatorio") Long buqueId,
    String titulo,
    @Valid List<InspeccionZonaRequest> zonas
) {}
