package es.psc.smartport.dto;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Estado de la descarga de un buque bajo el enfoque de cierre manual.
 *
 * <p>Todo lo "descargado" que aparece aquí sale de jornadas <b>cerradas</b>: no hay
 * medición continua. Mientras no se cierre ninguna jornada no hay ritmo real y por
 * tanto no hay {@code finProyectado} — solo el {@code finPrevisto} del plan.
 *
 * @param descargadoT       suma de toneladas reales de las jornadas cerradas
 * @param avancePct         descargado / total, SIN capar a 100
 * @param sobrecumplimiento true si se ha descargado más de lo declarado en el manifiesto
 * @param ritmoRealT        descargado / jornadas cerradas. null sin jornadas cerradas
 * @param jornadasRestantes ceil(pendiente / ritmoReal). null sin ritmo real
 * @param desviacionJornadas jornadas de más (+) o de menos (−) del proyectado frente al previsto
 * @param nivelDesviacion   ADELANTADO (≤0) · AJUSTADO (+1) · RETRASADO (≥+2). null sin proyección
 * @param notaProyeccion    por qué no hay proyección todavía, para que la UI lo diga
 */
public record SeguimientoBuqueDto(
    Long buqueId,
    String buque,
    String material,
    Double totalTon,
    Integer jornadasDia,
    OffsetDateTime fechaInicioDescarga,

    double descargadoT,
    Double pendienteT,
    Double avancePct,
    boolean sobrecumplimiento,

    long jornadasCerradas,
    Double ritmoRealT,
    Integer jornadasRestantes,

    FinDescargaDto finPrevisto,
    FinDescargaDto finProyectado,
    Integer desviacionJornadas,
    String nivelDesviacion,
    String notaProyeccion,
    /** Relevo escrito al cerrar la última jornada, para el turno que entra. */
    String relevoTurnoAnterior,

    JornadaDto jornadaActiva,
    List<JornadaDto> jornadas
) {

  /** Umbral de color de la desviación: ≤0 verde, +1 ámbar, ≥+2 rojo. */
  public static String nivel(int desviacionJornadas) {
    if (desviacionJornadas <= 0) return "ADELANTADO";
    if (desviacionJornadas == 1) return "AJUSTADO";
    return "RETRASADO";
  }
}
