package es.psc.smartport.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.LocalDate;

/**
 * Cuerpo de PUT /api/buques/{id}/jornadas/manos — declara las manos que hay en una
 * jornada concreta, frente a las que decía la plantilla.
 *
 * <p>Marca la jornada como {@code manosFijadas}, así que a partir de ese momento un
 * cambio en la plantilla del buque ya no la toca. Sin {@code fecha} se entiende la
 * fecha operativa de hoy para esa franja.
 */
public record ManosJornadaRequest(
    @NotBlank(message = "La franja es obligatoria") String franja,
    LocalDate fecha,
    @PositiveOrZero(message = "Las palas no pueden ser negativas") Integer palas,
    @PositiveOrZero(message = "Las grúas no pueden ser negativas") Integer gruas
) {}
