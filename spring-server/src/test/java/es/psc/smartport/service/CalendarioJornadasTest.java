package es.psc.smartport.service;

import es.psc.smartport.model.FranjaHoraria;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proyección de jornadas sobre el calendario de franjas.
 *
 * <p>El detalle que más se rompe es el cruce de día: la jornada de noche acaba a las
 * 00:00 del día siguiente y la de madrugada se trabaja entera en el día natural
 * siguiente al de su fecha operativa.
 */
class CalendarioJornadasTest {

  private static final LocalDate D = LocalDate.of(2026, 5, 7); // jueves

  @Nested
  @DisplayName("primera jornada según la hora de arranque")
  class Primera {

    @Test
    @DisplayName("arranque a media tarde → la jornada de tarde de ese día")
    void arranqueEnTarde() {
      var p = CalendarioJornadas.primera(D.atTime(14, 5), 4);

      assertThat(p.numero()).isEqualTo(1);
      assertThat(p.franja()).isEqualTo(FranjaHoraria.TARDE);
      assertThat(p.fecha()).isEqualTo(D);
      assertThat(p.fin()).isEqualTo(D.atTime(18, 0));
    }

    @Test
    @DisplayName("arranque de madrugada con 4 jornadas/día → esa madrugada es del día anterior")
    void arranqueEnMadrugadaCon4() {
      // Las 02:00 del día 7 son la jornada de madrugada de la fecha operativa del día 6.
      var p = CalendarioJornadas.primera(D.atTime(2, 0), 4);

      assertThat(p.franja()).isEqualTo(FranjaHoraria.MADRUGADA);
      assertThat(p.fecha()).isEqualTo(D.minusDays(1));
      assertThat(p.inicio()).isEqualTo(D.atStartOfDay());
      assertThat(p.fin()).isEqualTo(D.atTime(6, 0));
    }

    @Test
    @DisplayName("arranque de madrugada con 3 jornadas/día → salta a la mañana siguiente")
    void arranqueEnMadrugadaCon3() {
      // Con 3 jornadas/día la madrugada no se trabaja: la primera jornada posible es la
      // mañana de ese mismo día natural.
      var p = CalendarioJornadas.primera(D.atTime(2, 0), 3);

      assertThat(p.franja()).isEqualTo(FranjaHoraria.MANANA);
      assertThat(p.fecha()).isEqualTo(D);
      assertThat(p.inicio()).isEqualTo(D.atTime(6, 0));
    }
  }

  @Nested
  @DisplayName("avance sobre el calendario")
  class Avance {

    @Test
    @DisplayName("4 jornadas/día: la 4ª desde la tarde cae en la mañana del día siguiente")
    void cuatroPorDia() {
      var primera = CalendarioJornadas.primera(D.atTime(14, 5), 4); // TARDE

      // 2ª = noche del día 7 (acaba a las 00:00 del 8)
      var segunda = CalendarioJornadas.avanzar(primera, 2, 4);
      assertThat(segunda.franja()).isEqualTo(FranjaHoraria.NOCHE);
      assertThat(segunda.fin()).isEqualTo(D.plusDays(1).atStartOfDay());

      // 3ª = madrugada, ya en el día natural 8
      var tercera = CalendarioJornadas.avanzar(primera, 3, 4);
      assertThat(tercera.franja()).isEqualTo(FranjaHoraria.MADRUGADA);
      assertThat(tercera.fin()).isEqualTo(D.plusDays(1).atTime(6, 0));

      // 4ª = mañana del día 8
      var cuarta = CalendarioJornadas.avanzar(primera, 4, 4);
      assertThat(cuarta.franja()).isEqualTo(FranjaHoraria.MANANA);
      assertThat(cuarta.fecha()).isEqualTo(D.plusDays(1));
      assertThat(cuarta.numero()).isEqualTo(4);
    }

    @Test
    @DisplayName("3 jornadas/día: se salta la madrugada al cambiar de día")
    void tresPorDia() {
      var primera = CalendarioJornadas.primera(D.atTime(14, 5), 3); // TARDE

      var segunda = CalendarioJornadas.avanzar(primera, 2, 3);
      assertThat(segunda.franja()).isEqualTo(FranjaHoraria.NOCHE);

      // La siguiente NO es madrugada: con 3 jornadas/día se para a las 00:00 y se
      // reanuda a las 06:00 del día siguiente.
      var tercera = CalendarioJornadas.avanzar(primera, 3, 3);
      assertThat(tercera.franja()).isEqualTo(FranjaHoraria.MANANA);
      assertThat(tercera.fecha()).isEqualTo(D.plusDays(1));
    }

    @Test
    @DisplayName("avanzar 1 devuelve la propia primera jornada")
    void avanzarUnoEsIdentidad() {
      var primera = CalendarioJornadas.primera(D.atTime(8, 0), 4);
      assertThat(CalendarioJornadas.avanzar(primera, 1, 4)).isEqualTo(primera);
    }
  }

  @Test
  @DisplayName("fin: proyecta el final de la última jornada del plan")
  void finDelPlan() {
    // 5 jornadas desde la mañana del día 7 con 4/día → mañana del día 8.
    var fin = CalendarioJornadas.fin(D.atTime(6, 0), 4, 5);

    assertThat(fin).isNotNull();
    assertThat(fin.numero()).isEqualTo(5);
    assertThat(fin.franja()).isEqualTo(FranjaHoraria.MANANA);
    assertThat(fin.fin()).isEqualTo(D.plusDays(1).atTime(12, 0));
  }

  @Test
  @DisplayName("fin sin jornadas que proyectar → null, sin inventarse una fecha")
  void finSinJornadas() {
    assertThat(CalendarioJornadas.fin(D.atTime(6, 0), 4, 0)).isNull();
  }

  @Test
  @DisplayName("contar reconstruye el tamaño del plan a partir de su fecha final")
  void contarReconstruyeElPlan() {
    LocalDateTime inicio = D.atTime(6, 0);
    LocalDateTime fin = D.plusDays(1).atTime(12, 0);

    // Es la operación inversa de fin(): 5 jornadas llevan justo hasta ahí.
    assertThat(CalendarioJornadas.contar(inicio, 4, fin)).isEqualTo(5);
    assertThat(CalendarioJornadas.contar(inicio, 4, CalendarioJornadas.fin(inicio, 4, 9).fin()))
        .isEqualTo(9);
  }

  @Test
  @DisplayName("contar con fin anterior al inicio → 0")
  void contarFinAnterior() {
    assertThat(CalendarioJornadas.contar(D.atTime(6, 0), 4, D.minusDays(1).atTime(6, 0))).isZero();
    assertThat(CalendarioJornadas.contar(D.atTime(6, 0), 4, null)).isZero();
  }
}
