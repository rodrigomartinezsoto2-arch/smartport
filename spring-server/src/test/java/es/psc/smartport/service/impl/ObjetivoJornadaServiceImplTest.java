package es.psc.smartport.service.impl;

import es.psc.smartport.dto.ObjetivoCalculoDto;
import es.psc.smartport.model.RendimientoMaterial;
import es.psc.smartport.repository.JornadaRepository;
import es.psc.smartport.repository.RendimientoMaterialRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Cálculo del objetivo de jornada con rendimiento decreciente.
 *
 * <p>La regla: cada mano adicional aporta el 85 % de la anterior, así que n manos rinden
 * {@code (1 − 0,85ⁿ) / 0,15} y el factor es esa capacidad dividida entre la de las manos
 * de referencia.
 */
@ExtendWith(MockitoExtension.class)
class ObjetivoJornadaServiceImplTest {

  @Mock private RendimientoMaterialRepository rendimientos;
  @Mock private JornadaRepository jornadas;

  private ObjetivoJornadaServiceImpl service() {
    return new ObjetivoJornadaServiceImpl(rendimientos, jornadas);
  }

  /** Clínker: 1.000 t con una cuadrilla de referencia de 2 palas + 1 grúa = 3 manos. */
  private RendimientoMaterial clinker() {
    RendimientoMaterial r = new RendimientoMaterial();
    r.setId(1L);
    r.setMaterial("Clinker");
    r.setTJornadaBase(1000.0);
    r.setPalasReferencia(2);
    r.setGruasReferencia(1);
    r.setNMuestras(12);
    r.setFuente("HISTORICO");
    return r;
  }

  @Test
  @DisplayName("con la cuadrilla de referencia el objetivo es la base tal cual")
  void manosIgualesAReferencia_objetivoEsLaBase() {
    when(rendimientos.findByMaterial("Clinker")).thenReturn(Optional.of(clinker()));

    ObjetivoCalculoDto o = service().calcular("Clinker", 2, 1);

    assertThat(o.objetivoT()).isEqualTo(1000.0);
    assertThat(o.factorManos()).isEqualTo(1.0);
    assertThat(o.manos()).isEqualTo(3);
    assertThat(o.manosReferencia()).isEqualTo(3);
    assertThat(o.estimado()).isFalse();
  }

  @Test
  @DisplayName("una mano más NO suma proporcional: aporta el 85 % de la anterior")
  void manoAdicional_rendimientoDecreciente() {
    when(rendimientos.findByMaterial("Clinker")).thenReturn(Optional.of(clinker()));

    ObjetivoCalculoDto o = service().calcular("Clinker", 3, 1); // 4 manos vs 3

    // capacidad(4)/capacidad(3) = 3,186625/2,5725 = 1,23874
    assertThat(o.factorManos()).isEqualTo(1.24);
    assertThat(o.objetivoT()).isCloseTo(1238.74, within(0.01));
    // Proporcional (4/3) habría dado 1.333: la diferencia es lo que se estorban entre sí.
    assertThat(o.objetivoT()).isLessThan(1333.0);
  }

  @Test
  @DisplayName("menos manos que la referencia bajan el objetivo por debajo de la base")
  void menosManos_objetivoMenor() {
    when(rendimientos.findByMaterial("Clinker")).thenReturn(Optional.of(clinker()));

    ObjetivoCalculoDto o = service().calcular("Clinker", 2, 0); // 2 manos vs 3

    // capacidad(2)/capacidad(3) = 1,85/2,5725 = 0,71914
    assertThat(o.objetivoT()).isCloseTo(719.14, within(0.01));
  }

  @Test
  @DisplayName("poner o quitar UNA grúa mueve el objetivo, aunque haya palas de sobra")
  void unaGruaMasMueveElObjetivo() {
    when(rendimientos.findByMaterial("Clinker")).thenReturn(Optional.of(clinker()));

    // Este es el caso que rompía la fórmula por dimensiones separadas: con 0 grúas y una
    // referencia de 1, poner la primera grúa no cambiaba nada.
    ObjetivoCalculoDto sinGrua = service().calcular("Clinker", 2, 0);
    ObjetivoCalculoDto conGrua = service().calcular("Clinker", 2, 1);
    ObjetivoCalculoDto dosGruas = service().calcular("Clinker", 2, 2);

    assertThat(conGrua.objetivoT()).isGreaterThan(sinGrua.objetivoT());
    assertThat(dosGruas.objetivoT()).isGreaterThan(conGrua.objetivoT());
  }

  @Test
  @DisplayName("referencia 0 → no hay con qué comparar y la base se toma tal cual")
  void referenciaCero_noEscala() {
    RendimientoMaterial sinRef = clinker();
    sinRef.setPalasReferencia(0);
    sinRef.setGruasReferencia(0);
    when(rendimientos.findByMaterial("Clinker")).thenReturn(Optional.of(sinRef));

    assertThat(service().calcular("Clinker", 5, 3).objetivoT()).isEqualTo(1000.0);
  }

  @Test
  @DisplayName("sin ninguna mano asignada → objetivo 0, ahí sí")
  void sinNingunaMano_objetivoCero() {
    when(rendimientos.findByMaterial("Clinker")).thenReturn(Optional.of(clinker()));

    ObjetivoCalculoDto o = service().calcular("Clinker", 0, 0);

    assertThat(o.objetivoT()).isZero();
  }

  @Test
  @DisplayName("material sin histórico → base global prestada y marcado como estimado")
  void materialSinHistorico_estimado() {
    when(rendimientos.findByMaterial(anyString())).thenReturn(Optional.empty());
    when(rendimientos.baseMediaGlobal()).thenReturn(1200.0);

    ObjetivoCalculoDto o = service().calcular("Bauxita", 3, 1);

    assertThat(o.estimado()).isTrue();
    assertThat(o.fuente()).isEqualTo("GLOBAL");
    assertThat(o.material()).isNull();
    // Sin saber con qué manos se midió la base, las referencias son las propias manos:
    // los factores salen 1 y el objetivo es la base, que es lo único defendible.
    assertThat(o.objetivoT()).isEqualTo(1200.0);
  }

  @Test
  @DisplayName("sin histórico de ningún material → sin datos, nunca una cifra inventada")
  void sinNingunHistorico_sinDatos() {
    when(rendimientos.findByMaterial(anyString())).thenReturn(Optional.empty());
    when(rendimientos.baseMediaGlobal()).thenReturn(null);

    ObjetivoCalculoDto o = service().calcular("Bauxita", 2, 1);

    assertThat(o.objetivoT()).isNull();
    assertThat(o.fuente()).isEqualTo("SIN_DATOS");
    assertThat(o.estimado()).isTrue();
  }

  @Test
  @DisplayName("material null (buque sin tipo de carga) → no revienta")
  void materialNull_noRevienta() {
    when(rendimientos.baseMediaGlobal()).thenReturn(900.0);

    ObjetivoCalculoDto o = service().calcular(null, 2, 2);

    assertThat(o.estimado()).isTrue();
    assertThat(o.objetivoT()).isEqualTo(900.0);
  }

  @Test
  @DisplayName("manos negativas se tratan como 0, sin objetivos negativos")
  void manosNegativas_seAcotan() {
    when(rendimientos.findByMaterial("Clinker")).thenReturn(Optional.of(clinker()));

    ObjetivoCalculoDto o = service().calcular("Clinker", -3, 0);

    assertThat(o.palas()).isZero();
    assertThat(o.objetivoT()).isZero();
  }
}
