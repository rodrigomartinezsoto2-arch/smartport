package es.psc.smartport.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/**
 * Cuerpo de POST /api/buques/{id}/descargas — registra/actualiza (upsert por
 * buque+fecha+jornada) el avance de una jornada.
 */
public record DescargaJornadaRequest(
    @NotNull(message = "La jornada es obligatoria") Integer jornada,
    LocalDate fecha,
    Double objetivoTon,
    Double realTon
) {}
