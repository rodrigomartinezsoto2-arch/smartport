package es.psc.smartport.service;

import es.psc.smartport.model.FranjaHoraria;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Proyecta jornadas sobre el calendario real de franjas.
 *
 * <p>Traduce "faltan 7 jornadas" a "termina el jueves a las 18:00, jornada 23", que es
 * lo único accionable para quien planifica el muelle. Con 3 jornadas/día se trabaja de
 * 06:00 a 00:00 y con 4 las 24 h.
 *
 * <p>El detalle que se cuela siempre: la <em>fecha operativa</em> de una jornada no es
 * su día natural. La jornada de noche del día D acaba a las 00:00 del D+1 y la de
 * madrugada del día D se trabaja entera entre las 00:00 y las 06:00 del D+1. Aquí
 * "fecha" es siempre la operativa; convertir a reloj es cosa de {@link FranjaHoraria}.
 */
public final class CalendarioJornadas {

  private CalendarioJornadas() {
  }

  /**
   * Una jornada situada en el calendario.
   *
   * @param numero ordinal dentro de la descarga (1..N)
   * @param fecha  fecha operativa
   * @param franja franja de trabajo
   * @param inicio momento de reloj en que empieza
   * @param fin    momento de reloj en que termina
   */
  public record Posicion(int numero, LocalDate fecha, FranjaHoraria franja,
                         LocalDateTime inicio, LocalDateTime fin) {
  }

  /**
   * Sitúa la primera jornada a partir del momento en que arranca la descarga.
   *
   * <p>Si el arranque cae dentro de una franja que se trabaja, esa es la primera jornada
   * (aunque se entre a media franja: la jornada es la unidad, no se parte). Si cae en una
   * franja no trabajada — madrugada con 3 jornadas/día — se empieza en la siguiente
   * franja trabajada.
   */
  public static Posicion primera(LocalDateTime inicio, int jornadasDia) {
    int porDia = normalizar(jornadasDia);
    FranjaHoraria franja = FranjaHoraria.de(inicio.toLocalTime());

    // La madrugada de la fecha operativa D transcurre en el día natural D+1, así que el
    // reloj va un día por delante de la fecha operativa.
    LocalDate fecha = franja == FranjaHoraria.MADRUGADA
        ? inicio.toLocalDate().minusDays(1)
        : inicio.toLocalDate();

    int slot = franja.indice();
    if (slot >= porDia) {
      // Franja fuera del turno del buque (madrugada trabajando 3/día): a la mañana
      // siguiente, que es la primera franja de la siguiente fecha operativa.
      fecha = fecha.plusDays(1);
      slot = 0;
    }
    return posicion(1, fecha, slot);
  }

  /**
   * Jornada que hace la número {@code n} (1-based) contando desde {@code primera}.
   * {@code n = 1} devuelve la propia primera.
   */
  public static Posicion avanzar(Posicion primera, int n, int jornadasDia) {
    int porDia = normalizar(jornadasDia);
    int pasos = Math.max(1, n) - 1;
    int absoluto = primera.franja().indice() + pasos;
    LocalDate fecha = primera.fecha().plusDays(absoluto / porDia);
    return posicion(primera.numero() + pasos, fecha, absoluto % porDia);
  }

  /**
   * Fin de la última de {@code totalJornadas} jornadas empezando en {@code inicio}.
   * Devuelve null si no hay jornadas que proyectar.
   */
  public static Posicion fin(LocalDateTime inicio, int jornadasDia, int totalJornadas) {
    if (totalJornadas <= 0) return null;
    return avanzar(primera(inicio, jornadasDia), totalJornadas, jornadasDia);
  }

  /**
   * Cuántas jornadas caben entre {@code inicio} y {@code fin}, es decir, de cuántas
   * jornadas se compuso un plan del que solo se guardó la fecha final.
   *
   * <p>Se usa para reconstruir el tamaño del plan original a partir de
   * {@code buque.fin_previsto}, que es lo único que se persiste de él.
   */
  public static int contar(LocalDateTime inicio, int jornadasDia, LocalDateTime fin) {
    if (fin == null || !fin.isAfter(inicio)) return 0;
    Posicion primera = primera(inicio, jornadasDia);
    // Se avanza jornada a jornada en vez de dividir horas: con 3 jornadas/día el
    // calendario tiene un hueco nocturno de 6 h que rompe cualquier regla de tres.
    for (int n = 1; n <= MAX_JORNADAS; n++) {
      if (!avanzar(primera, n, jornadasDia).fin().isBefore(fin)) return n;
    }
    return MAX_JORNADAS;
  }

  /** Tope de seguridad: ~2 años de descarga continua. Evita bucles infinitos con datos absurdos. */
  private static final int MAX_JORNADAS = 3000;

  private static Posicion posicion(int numero, LocalDate fecha, int slot) {
    FranjaHoraria franja = FranjaHoraria.porIndice(slot);
    return new Posicion(numero, fecha, franja, franja.inicioEn(fecha), franja.finEn(fecha));
  }

  /** El calendario solo sabe planificar 3 o 4 jornadas/día; cualquier otra cosa es 4. */
  private static int normalizar(int jornadasDia) {
    return jornadasDia == 3 ? 3 : 4;
  }
}
