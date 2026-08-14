package es.psc.smartport.service.impl;

import es.psc.smartport.model.RendimientoMaterial;
import es.psc.smartport.repository.JornadaRepository;
import es.psc.smartport.repository.RendimientoMaterialRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * El sistema aprende de las jornadas que se van cerrando.
 *
 * <p>Antes, {@code rendimiento_material} se sembraba en la migración y no se volvía a
 * tocar: el objetivo se calculaba con un histórico congelado y cerrar jornadas nuevas no
 * mejoraba nada. Ahora cada cierre reajusta la base del material.
 */
@ExtendWith(MockitoExtension.class)
class AprendizajeHistoricoTest {

  @Mock private RendimientoMaterialRepository rendimientos;
  @Mock private JornadaRepository jornadas;

  private ObjetivoJornadaServiceImpl service() {
    return new ObjetivoJornadaServiceImpl(rendimientos, jornadas);
  }

  /** Fila de {@code ritmoPorMaterial()}: material, sumReal, sumManos, n, avgPalas, avgGruas. */
  private Object[] fila(String material, double sumReal, double sumManos, long n,
                        double avgPalas, double avgGruas) {
    return new Object[]{material, sumReal, sumManos, n, avgPalas, avgGruas};
  }

  private RendimientoMaterial base(String material, double tJornada, String fuente) {
    RendimientoMaterial r = new RendimientoMaterial();
    r.setId(1L);
    r.setMaterial(material);
    r.setTJornadaBase(tJornada);
    r.setPalasReferencia(2);
    r.setGruasReferencia(1);
    r.setNMuestras(10);
    r.setFuente(fuente);
    return r;
  }

  @Test
  @DisplayName("cerrar jornadas por encima del histórico sube la base del material")
  void rendimientoMejor_subeLaBase() {
    // Histórico congelado en 1.000 T. Lo real: 12.000 T en 4 jornadas = 3.000 T de media.
    when(rendimientos.findByMaterial("Clinker")).thenReturn(Optional.of(base("Clinker", 1000.0, "HISTORICO")));
    when(jornadas.ritmoPorMaterial()).thenReturn(List.<Object[]>of(
        fila("Clinker", 12000.0, 12.0, 4L, 2.0, 1.0)));

    assertThat(service().recalcularDesdeHistorico()).isEqualTo(1);

    ArgumentCaptor<RendimientoMaterial> captor = ArgumentCaptor.forClass(RendimientoMaterial.class);
    verify(rendimientos).save(captor.capture());
    RendimientoMaterial guardado = captor.getValue();

    assertThat(guardado.getTJornadaBase()).isEqualTo(3000.0);
    assertThat(guardado.getNMuestras()).isEqualTo(4);
    assertThat(guardado.getFuente()).isEqualTo("HISTORICO");
  }

  @Test
  @DisplayName("cerrar jornadas por debajo del histórico baja la base: aprende en los dos sentidos")
  void rendimientoPeor_bajaLaBase() {
    when(rendimientos.findByMaterial("Clinker")).thenReturn(Optional.of(base("Clinker", 3000.0, "HISTORICO")));
    when(jornadas.ritmoPorMaterial()).thenReturn(List.<Object[]>of(
        fila("Clinker", 2000.0, 8.0, 4L, 2.0, 0.0)));

    service().recalcularDesdeHistorico();

    ArgumentCaptor<RendimientoMaterial> captor = ArgumentCaptor.forClass(RendimientoMaterial.class);
    verify(rendimientos).save(captor.capture());
    assertThat(captor.getValue().getTJornadaBase()).isEqualTo(500.0);
  }

  @Test
  @DisplayName("las manos de referencia se ajustan a la cuadrilla real de las jornadas cerradas")
  void referenciaSigueALaCuadrillaReal() {
    when(rendimientos.findByMaterial("Soja")).thenReturn(Optional.empty());
    // Media de 3,4 palas y 1,6 grúas → se redondea a 3 y 2.
    when(jornadas.ritmoPorMaterial()).thenReturn(List.<Object[]>of(
        fila("Soja", 10000.0, 25.0, 5L, 3.4, 1.6)));

    service().recalcularDesdeHistorico();

    ArgumentCaptor<RendimientoMaterial> captor = ArgumentCaptor.forClass(RendimientoMaterial.class);
    verify(rendimientos).save(captor.capture());
    assertThat(captor.getValue().getPalasReferencia()).isEqualTo(3);
    assertThat(captor.getValue().getGruasReferencia()).isEqualTo(2);
  }

  @Test
  @DisplayName("una base introducida a mano no la pisa el histórico")
  void baseManual_seRespeta() {
    when(rendimientos.findByMaterial("Clinker")).thenReturn(Optional.of(base("Clinker", 1000.0, "MANUAL")));
    when(jornadas.ritmoPorMaterial()).thenReturn(List.<Object[]>of(
        fila("Clinker", 12000.0, 12.0, 4L, 2.0, 1.0)));

    assertThat(service().recalcularDesdeHistorico()).isZero();
    verify(rendimientos, never()).save(any());
  }

  @Test
  @DisplayName("sin jornadas cerradas no se toca nada")
  void sinHistorico_noEscribe() {
    when(jornadas.ritmoPorMaterial()).thenReturn(List.<Object[]>of());

    assertThat(service().recalcularDesdeHistorico()).isZero();
    verify(rendimientos, never()).save(any());
  }
}
