package es.psc.smartport.service.impl;

import es.psc.smartport.dto.EstimacionDto;
import es.psc.smartport.model.Buque;
import es.psc.smartport.model.DescargaJornada;
import es.psc.smartport.repository.BuqueRepository;
import es.psc.smartport.repository.DescargaJornadaRepository;
import es.psc.smartport.repository.ManoJornadaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** Tests unitarios del estimador de jornadas por rendimiento histórico (Mockito, sin BD). */
@ExtendWith(MockitoExtension.class)
class EstimacionServiceImplTest {

  @Mock private BuqueRepository buques;
  @Mock private DescargaJornadaRepository descargas;
  @Mock private ManoJornadaRepository manos;

  private EstimacionServiceImpl service() {
    return new EstimacionServiceImpl(buques, descargas, manos);
  }

  private Buque buque(String tipoCarga) {
    Buque b = new Buque();
    b.setId(1L);
    b.setTipoCarga(tipoCarga);
    return b;
  }

  private DescargaJornada descarga(double objetivo, double real) {
    DescargaJornada d = new DescargaJornada();
    d.setObjetivoTon(objetivo);
    d.setRealTon(real);
    return d;
  }

  @Test
  @DisplayName("histórico del material conocido → ritmo y jornadas exactas (base MATERIAL)")
  void historicoConocido_calculoExacto() {
    // Histórico Clínker: 12.000 t reales con 6 manos → ritmo = 2.000 t/mano.
    when(buques.findById(1L)).thenReturn(Optional.of(buque("Clínker")));
    when(descargas.ritmoPorMaterial()).thenReturn(List.<Object[]>of(
        new Object[]{"Clínker", 12000.0, 6.0}));
    // Pendiente = objetivo 10.000 − real 2.000 = 8.000. Manos última jornada = 2.
    when(descargas.findByBuqueIdOrderByJornadaAsc(1L)).thenReturn(List.of(descarga(10000, 2000)));
    when(manos.manosUltimaJornada(1L)).thenReturn(2L);

    EstimacionDto e = service().estimar(1L);

    assertThat(e.ritmoPorMano()).isEqualTo(2000.0);
    assertThat(e.base()).isEqualTo("MATERIAL");
    // ceil(8000 / (2000 × 2)) = 2 ; objetivo sugerido = 8000 / 2 = 4000
    assertThat(e.jornadasEstimadas()).isEqualTo(2);
    assertThat(e.objetivoSugeridoPorJornada()).isEqualTo(4000.0);
  }

  @Test
  @DisplayName("material sin histórico → usa el ritmo global (base GLOBAL)")
  void materialSinHistorico_fallbackGlobal() {
    when(buques.findById(1L)).thenReturn(Optional.of(buque("Azufre"))); // no está en el histórico
    when(descargas.ritmoPorMaterial()).thenReturn(List.<Object[]>of(
        new Object[]{"Clínker", 12000.0, 6.0},
        new Object[]{"Soja", 6000.0, 4.0}));
    // Global = (12000+6000) / (6+4) = 1800 t/mano.
    when(descargas.findByBuqueIdOrderByJornadaAsc(1L)).thenReturn(List.of(descarga(9000, 0)));
    when(manos.manosUltimaJornada(1L)).thenReturn(3L);

    EstimacionDto e = service().estimar(1L);

    assertThat(e.base()).isEqualTo("GLOBAL");
    assertThat(e.ritmoPorMano()).isEqualTo(1800.0);
    // ceil(9000 / (1800 × 3)) = ceil(1.66) = 2
    assertThat(e.jornadasEstimadas()).isEqualTo(2);
  }

  @Test
  @DisplayName("redondeo: pendiente no divisible → ceil hacia arriba")
  void redondeoCeil() {
    when(buques.findById(1L)).thenReturn(Optional.of(buque("Clínker")));
    when(descargas.ritmoPorMaterial()).thenReturn(List.<Object[]>of(new Object[]{"Clínker", 12000.0, 6.0}));
    // Pendiente 8.500 ; ritmo 2000 ; manos 2 → 8500/4000 = 2,125 → ceil = 3
    when(descargas.findByBuqueIdOrderByJornadaAsc(1L)).thenReturn(List.of(descarga(8500, 0)));
    when(manos.manosUltimaJornada(1L)).thenReturn(2L);

    EstimacionDto e = service().estimar(1L);

    assertThat(e.jornadasEstimadas()).isEqualTo(3);
    assertThat(e.objetivoSugeridoPorJornada()).isEqualTo(8500.0 / 3);
  }

  @Test
  @DisplayName("sin histórico en absoluto → estimación vacía (todo null)")
  void sinHistorico_vacia() {
    when(buques.findById(1L)).thenReturn(Optional.of(buque("Clínker")));
    when(descargas.ritmoPorMaterial()).thenReturn(List.<Object[]>of()); // vacío
    when(descargas.findByBuqueIdOrderByJornadaAsc(1L)).thenReturn(List.of(descarga(8000, 0)));
    when(manos.manosUltimaJornada(1L)).thenReturn(2L);

    EstimacionDto e = service().estimar(1L);

    assertThat(e.ritmoPorMano()).isNull();
    assertThat(e.jornadasEstimadas()).isNull();
    assertThat(e.objetivoSugeridoPorJornada()).isNull();
    assertThat(e.base()).isNull();
  }

  @Test
  @DisplayName("sin manos (N=0) → estimación vacía, sin división por cero")
  void sinManos_vacia() {
    when(buques.findById(1L)).thenReturn(Optional.of(buque("Clínker")));
    when(descargas.ritmoPorMaterial()).thenReturn(List.<Object[]>of(new Object[]{"Clínker", 12000.0, 6.0}));
    when(descargas.findByBuqueIdOrderByJornadaAsc(1L)).thenReturn(List.of(descarga(8000, 0)));
    when(manos.manosUltimaJornada(1L)).thenReturn(0L);

    assertThat(service().estimar(1L).jornadasEstimadas()).isNull();
  }

  @Test
  @DisplayName("sin pendiente (T=0, ya descargado) → estimación vacía")
  void sinPendiente_vacia() {
    when(buques.findById(1L)).thenReturn(Optional.of(buque("Clínker")));
    when(descargas.ritmoPorMaterial()).thenReturn(List.<Object[]>of(new Object[]{"Clínker", 12000.0, 6.0}));
    when(descargas.findByBuqueIdOrderByJornadaAsc(1L)).thenReturn(List.of(descarga(5000, 5000)));
    when(manos.manosUltimaJornada(1L)).thenReturn(2L);

    assertThat(service().estimar(1L).jornadasEstimadas()).isNull();
  }

  @Test
  @DisplayName("buque inexistente → estimación vacía")
  void buqueInexistente_vacia() {
    when(buques.findById(99L)).thenReturn(Optional.empty());
    assertThat(service().estimar(99L).ritmoPorMano()).isNull();
  }
}
