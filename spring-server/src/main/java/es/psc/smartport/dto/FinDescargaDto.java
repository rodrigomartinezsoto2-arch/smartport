package es.psc.smartport.dto;

import es.psc.smartport.service.CalendarioJornadas;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Una fecha de fin de descarga situada en el calendario de franjas.
 *
 * <p>Se da con día, hora de fin de la franja y número de jornada porque "faltan 7
 * jornadas" no le sirve a nadie para planificar el muelle: hace falta saber que termina
 * el jueves a las 18:00.
 *
 * @param fin            momento exacto en que acaba la última jornada
 * @param fecha          fecha operativa de esa jornada
 * @param franja         franja en que termina
 * @param rango          horario de esa franja, p. ej. {@code 12:00–18:00}
 * @param numeroJornada  ordinal de la jornada final dentro de la descarga
 * @param jornadasTotales jornadas contadas para llegar hasta ahí
 */
public record FinDescargaDto(
    LocalDateTime fin,
    LocalDate fecha,
    String franja,
    String rango,
    Integer numeroJornada,
    Integer jornadasTotales
) {

  public static FinDescargaDto de(CalendarioJornadas.Posicion p, int jornadasTotales) {
    if (p == null) return null;
    return new FinDescargaDto(p.fin(), p.fecha(), p.franja().name(), p.franja().rango(),
        p.numero(), jornadasTotales);
  }
}
