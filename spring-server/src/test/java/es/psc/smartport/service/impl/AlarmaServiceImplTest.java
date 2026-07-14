package es.psc.smartport.service.impl;

import es.psc.smartport.dto.AlarmaResumenDto;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Alarma;
import es.psc.smartport.model.SeveridadAlarma;
import es.psc.smartport.repository.AlarmaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Tests unitarios del servicio de alarmas (Mockito, sin BD). */
@ExtendWith(MockitoExtension.class)
class AlarmaServiceImplTest {

  @Mock private AlarmaRepository alarmas;

  private AlarmaServiceImpl service() {
    return new AlarmaServiceImpl(alarmas);
  }

  private Alarma alarma(long id) {
    Alarma a = new Alarma();
    a.setId(id);
    a.setTitulo("t");
    a.setSeveridad(SeveridadAlarma.MEDIA);
    a.setReconocida(false);
    a.setResuelta(false);
    return a;
  }

  @Test
  @DisplayName("listar(false) usa las no resueltas; listar(true) todas")
  void listar_segunResuelta() {
    when(alarmas.findByResueltaFalseOrderBySeveridadDescCreadoEnDesc()).thenReturn(List.of(alarma(1)));
    when(alarmas.findAllByOrderBySeveridadDescCreadoEnDesc()).thenReturn(List.of(alarma(1), alarma(2)));

    assertThat(service().listar(false)).hasSize(1);
    assertThat(service().listar(true)).hasSize(2);
  }

  @Test
  @DisplayName("resumen: agrupa el conteo por severidad y calcula el total")
  void resumen_agrupaPorSeveridad() {
    when(alarmas.contarActivasPorSeveridad()).thenReturn(List.of(
        new Object[]{SeveridadAlarma.MEDIA, 2L},
        new Object[]{SeveridadAlarma.ALTA, 1L}));

    AlarmaResumenDto r = service().resumen();

    assertThat(r.MEDIA()).isEqualTo(2);
    assertThat(r.ALTA()).isEqualTo(1);
    assertThat(r.total()).isEqualTo(3);
  }

  @Test
  @DisplayName("reconocer: marca reconocida y guarda")
  void reconocer_marcaReconocida() {
    Alarma a = alarma(1);
    when(alarmas.findById(1L)).thenReturn(Optional.of(a));
    when(alarmas.save(any(Alarma.class))).thenAnswer(inv -> inv.getArgument(0));

    service().reconocer(1L);

    assertThat(a.getReconocida()).isTrue();
    verify(alarmas).save(a);
  }

  @Test
  @DisplayName("resolver: marca resuelta y reconocida")
  void resolver_marcaResuelta() {
    Alarma a = alarma(1);
    when(alarmas.findById(1L)).thenReturn(Optional.of(a));
    when(alarmas.save(any(Alarma.class))).thenAnswer(inv -> inv.getArgument(0));

    service().resolver(1L);

    assertThat(a.getResuelta()).isTrue();
    assertThat(a.getReconocida()).isTrue();
  }

  @Test
  @DisplayName("reconocer alarma inexistente → notFound")
  void reconocerInexistente_notFound() {
    when(alarmas.findById(99L)).thenReturn(Optional.empty());
    assertThatThrownBy(() -> service().reconocer(99L)).isInstanceOf(ApiException.class);
  }
}
