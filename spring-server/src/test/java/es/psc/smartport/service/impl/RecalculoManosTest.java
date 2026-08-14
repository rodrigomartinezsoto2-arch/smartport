package es.psc.smartport.service.impl;

import es.psc.smartport.dto.ObjetivoCalculoDto;
import es.psc.smartport.model.Buque;
import es.psc.smartport.model.EstadoJornada;
import es.psc.smartport.model.FranjaHoraria;
import es.psc.smartport.model.Jornada;
import es.psc.smartport.model.ManoJornada;
import es.psc.smartport.model.TipoMano;
import es.psc.smartport.repository.BuqueRepository;
import es.psc.smartport.repository.JornadaRepository;
import es.psc.smartport.repository.ManoJornadaRepository;
import es.psc.smartport.repository.UsuarioRepository;
import es.psc.smartport.service.ObjetivoJornadaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Al cambiar la plantilla de manos del buque, ¿qué jornadas se reescriben?
 *
 * <p>La regla: la plantilla es el plan y solo manda sobre lo que nadie ha tocado. Una
 * jornada con las manos declaradas a mano — o ya cerrada — conserva las suyas, porque
 * son un dato sobre lo que pasó y no una previsión.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RecalculoManosTest {

  @Mock private JornadaRepository jornadas;
  @Mock private BuqueRepository buques;
  @Mock private ManoJornadaRepository manos;
  @Mock private UsuarioRepository usuarios;
  @Mock private ObjetivoJornadaService objetivos;

  private static final Long BUQUE_ID = 1L;

  private Buque buque() {
    Buque b = new Buque();
    b.setId(BUQUE_ID);
    b.setTipoCarga("Clinker");
    b.setJornadasDiarias(4);
    b.setTotalTon(20000.0);
    return b;
  }

  private Jornada jornada(int numero, FranjaHoraria franja, int palas, int gruas,
                          boolean fijadas, EstadoJornada estado) {
    Jornada j = new Jornada();
    j.setId((long) numero);
    j.setBuque(buque());
    j.setNumero(numero);
    j.setFecha(LocalDate.now());
    j.setFranjaHoraria(franja);
    j.setPalas(palas);
    j.setGruas(gruas);
    j.setManosFijadas(fijadas);
    j.setEstado(estado);
    if (estado == EstadoJornada.CERRADA) {
      j.setRealT(1000.0);
      j.setCerradaEn(OffsetDateTime.now());
    }
    return j;
  }

  /** Plantilla del buque: 1 pala y 0 grúas en todas las franjas. */
  private void plantillaDeUnaPala() {
    ManoJornada m = new ManoJornada();
    m.setJornada(1);
    m.setTipo(TipoMano.PALA);
    m.setCantidad(1);
    ManoJornada m2 = new ManoJornada();
    m2.setJornada(3);
    m2.setTipo(TipoMano.PALA);
    m2.setCantidad(1);
    when(manos.findByBuqueIdOrderByJornadaAsc(BUQUE_ID)).thenReturn(List.of(m, m2));
  }

  private JornadaServiceImpl service() {
    when(buques.findById(BUQUE_ID)).thenReturn(Optional.of(buque()));
    when(objetivos.calcular(anyString(), anyInt(), anyInt())).thenAnswer(inv -> {
      int p = inv.getArgument(1), g = inv.getArgument(2);
      // Objetivo ficticio pero dependiente de las manos, para poder distinguirlo.
      return new ObjetivoCalculoDto((p * 1000.0) + (g * 500.0), 1000.0, "Clinker",
          p, g, 1, 0, p + g, 1, 1.0, false, "HISTORICO", 5);
    });
    return new JornadaServiceImpl(jornadas, buques, manos, usuarios, objetivos);
  }

  @Test
  @DisplayName("una jornada con manos declaradas NO se reescribe con la plantilla")
  void jornadaFijada_conservaSusManos() {
    plantillaDeUnaPala();
    Jornada fijada = jornada(1, FranjaHoraria.MANANA, 5, 2, true, EstadoJornada.PLANIFICADA);
    when(jornadas.findByBuqueIdOrderByNumeroAsc(BUQUE_ID)).thenReturn(List.of(fijada));
    when(jornadas.save(any(Jornada.class))).thenAnswer(inv -> inv.getArgument(0));

    service().recalcularObjetivosAbiertos(BUQUE_ID);

    assertThat(fijada.getPalas()).isEqualTo(5);
    assertThat(fijada.getGruas()).isEqualTo(2);
    // El objetivo sí se rehace, pero con SUS manos: 5×1000 + 2×500.
    assertThat(fijada.getObjetivoT()).isEqualTo(6000.0);
  }

  @Test
  @DisplayName("una jornada heredada del plan SÍ se reescribe al cambiar la plantilla")
  void jornadaNoFijada_siguePlantilla() {
    plantillaDeUnaPala();
    Jornada heredada = jornada(1, FranjaHoraria.MANANA, 5, 2, false, EstadoJornada.PLANIFICADA);
    when(jornadas.findByBuqueIdOrderByNumeroAsc(BUQUE_ID)).thenReturn(List.of(heredada));
    when(jornadas.save(any(Jornada.class))).thenAnswer(inv -> inv.getArgument(0));

    service().recalcularObjetivosAbiertos(BUQUE_ID);

    assertThat(heredada.getPalas()).isEqualTo(1);
    assertThat(heredada.getGruas()).isZero();
    assertThat(heredada.getObjetivoT()).isEqualTo(1000.0);
  }

  @Test
  @DisplayName("una jornada cerrada no se toca, esté fijada o no")
  void jornadaCerrada_intocable() {
    plantillaDeUnaPala();
    Jornada cerrada = jornada(1, FranjaHoraria.MANANA, 4, 1, false, EstadoJornada.CERRADA);
    cerrada.setObjetivoT(9999.0);
    when(jornadas.findByBuqueIdOrderByNumeroAsc(BUQUE_ID)).thenReturn(List.of(cerrada));

    service().recalcularObjetivosAbiertos(BUQUE_ID);

    assertThat(cerrada.getPalas()).isEqualTo(4);
    assertThat(cerrada.getGruas()).isEqualTo(1);
    // Su objetivo es contra el que ya se midió el cumplimiento: reescribirlo lo falsearía.
    assertThat(cerrada.getObjetivoT()).isEqualTo(9999.0);
  }
}
