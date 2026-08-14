package es.psc.smartport.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Cuerpo de POST /api/buques/{id}/jornadas/cierre — el único momento en que entran
 * toneladas reales al sistema.
 *
 * <p>{@code fecha} y {@code franja} son opcionales: sin ellas se cierra la jornada que
 * esté corriendo ahora mismo, que es el caso normal desde el botón "Cerrar jornada".
 *
 * @param realT toneladas realmente descargadas en la jornada, contadas a mano
 * @param nota  relevo para el turno siguiente: lo que ningún número recoge (una bodega
 *              que da problemas, una pala averiada). Opcional.
 */
public record CierreJornadaRequest(
    @NotNull(message = "Las toneladas reales son obligatorias")
    @PositiveOrZero(message = "Las toneladas reales no pueden ser negativas")
    Double realT,
    LocalDate fecha,
    String franja,
    Integer palas,
    Integer gruas,
    @Size(max = 2000, message = "La nota no puede pasar de 2000 caracteres") String nota
) {}
