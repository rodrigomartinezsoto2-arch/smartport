package es.psc.smartport.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.OffsetDateTime;

/**
 * Cuerpo de POST/PUT de /api/buques. {@code estado} llega como texto y se
 * normaliza en el service (igual que el backend Node hacía .toUpperCase()).
 */
public record BuqueRequest(
    @NotBlank(message = "El nombre es obligatorio") String nombre,
    String imo,
    String bandera,
    Double eslora,
    Double manga,
    Double calado,
    String tipoCarga,
    String estado,
    Integer jornadasDiarias,
    OffsetDateTime etaInicio,
    OffsetDateTime etaFin,
    String muelle
) {}
