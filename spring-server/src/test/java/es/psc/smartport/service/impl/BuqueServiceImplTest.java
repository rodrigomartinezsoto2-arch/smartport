package es.psc.smartport.service.impl;

import es.psc.smartport.dto.ManoJornadaDto;
import es.psc.smartport.dto.ManosUpdateRequest;
import es.psc.smartport.dto.ResumenJornadaDto;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Buque;
import es.psc.smartport.model.DescargaJornada;
import es.psc.smartport.model.ManoJornada;
import es.psc.smartport.model.TipoMano;
import es.psc.smartport.repository.BuqueRepository;
import es.psc.smartport.repository.DescargaJornadaRepository;
import es.psc.smartport.repository.InspeccionRepository;
import es.psc.smartport.repository.ManoJornadaRepository;
import es.psc.smartport.repository.MaquinariaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Tests unitarios del servicio de buques (Mockito, sin BD). */
@ExtendWith(MockitoExtension.class)
class BuqueServiceImplTest {

  @Mock private BuqueRepository buques;
  @Mock private ManoJornadaRepository manos;
  @Mock private DescargaJornadaRepository descargas;
  @Mock private MaquinariaRepository maquinaria;
  @Mock private InspeccionRepository inspecciones;
  @Mock private es.psc.smartport.service.EstimacionService estimacion;

  private BuqueServiceImpl service() {
    return new BuqueServiceImpl(buques, manos, descargas, maquinaria, inspecciones, estimacion);
  }

  private DescargaJornada descarga(int jornada, Double objetivo, Double real) {
    DescargaJornada d = new DescargaJornada();
    d.setJornada(jornada);
    d.setObjetivoTon(objetivo);
    d.setRealTon(real);
    return d;
  }

  // ── Resumen ────────────────────────────────────────────────

  @Test
  @DisplayName("resumen: agrega objetivo vs real por jornada (sumando varias descargas de la misma jornada)")
  void resumen_agregaPorJornada() {
    when(buques.existsById(1L)).thenReturn(true);
    when(estimacion.estimar(1L)).thenReturn(es.psc.smartport.dto.EstimacionDto.vacia());
    when(descargas.findByBuqueIdOrderByJornadaAsc(1L)).thenReturn(List.of(
        descarga(1, 1000.0, 900.0),
        descarga(1, 500.0, 600.0),   // misma jornada → se suma
        descarga(2, 1500.0, 1580.0)));

    List<ResumenJornadaDto> resumen = service().resumen(1L);

    assertThat(resumen).hasSize(2);
    ResumenJornadaDto j1 = resumen.stream().filter(r -> r.jornada() == 1).findFirst().orElseThrow();
    assertThat(j1.objetivoTon()).isEqualTo(1500.0);
    assertThat(j1.realTon()).isEqualTo(1500.0);
    ResumenJornadaDto j2 = resumen.stream().filter(r -> r.jornada() == 2).findFirst().orElseThrow();
    assertThat(j2.objetivoTon()).isEqualTo(1500.0);
    assertThat(j2.realTon()).isEqualTo(1580.0);
  }

  @Test
  @DisplayName("resumen de buque inexistente → notFound")
  void resumenBuqueInexistente_notFound() {
    when(buques.existsById(99L)).thenReturn(false);

    assertThatThrownBy(() -> service().resumen(99L)).isInstanceOf(ApiException.class);
  }

  // ── Manos por jornada (upsert) ─────────────────────────────

  @Test
  @DisplayName("actualizar manos cuando ya existe (buque,jornada,tipo) → actualiza la MISMA fila, no duplica")
  void actualizarManos_upsertActualizaExistente() {
    Buque b = new Buque();
    b.setId(1L);
    ManoJornada existente = new ManoJornada();
    existente.setId(50L);
    existente.setBuque(b);
    existente.setJornada(1);
    existente.setTipo(TipoMano.PALA);
    existente.setCantidad(2);

    when(buques.findById(1L)).thenReturn(Optional.of(b));
    when(manos.findByBuqueIdAndJornadaAndTipo(1L, 1, TipoMano.PALA)).thenReturn(Optional.of(existente));
    when(manos.save(any(ManoJornada.class))).thenAnswer(inv -> inv.getArgument(0));

    List<ManoJornadaDto> res = service().actualizarManos(1L, 1, new ManosUpdateRequest(4, null));

    ArgumentCaptor<ManoJornada> captor = ArgumentCaptor.forClass(ManoJornada.class);
    verify(manos).save(captor.capture());
    ManoJornada guardada = captor.getValue();
    assertThat(guardada.getId()).isEqualTo(50L);   // misma fila
    assertThat(guardada.getCantidad()).isEqualTo(4);
    assertThat(res).hasSize(1);
  }

  @Test
  @DisplayName("actualizar manos cuando no existe → crea una fila nueva con el tipo indicado")
  void actualizarManos_creaNuevaSiNoExiste() {
    Buque b = new Buque();
    b.setId(1L);
    when(buques.findById(1L)).thenReturn(Optional.of(b));
    when(manos.findByBuqueIdAndJornadaAndTipo(1L, 2, TipoMano.GRUA)).thenReturn(Optional.empty());
    when(manos.save(any(ManoJornada.class))).thenAnswer(inv -> inv.getArgument(0));

    service().actualizarManos(1L, 2, new ManosUpdateRequest(null, 3));

    ArgumentCaptor<ManoJornada> captor = ArgumentCaptor.forClass(ManoJornada.class);
    verify(manos).save(captor.capture());
    ManoJornada guardada = captor.getValue();
    assertThat(guardada.getId()).isNull();
    assertThat(guardada.getTipo()).isEqualTo(TipoMano.GRUA);
    assertThat(guardada.getCantidad()).isEqualTo(3);
  }

  @Test
  @DisplayName("actualizar manos de buque inexistente → notFound")
  void actualizarManosBuqueInexistente_notFound() {
    when(buques.findById(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().actualizarManos(99L, 1, new ManosUpdateRequest(1, 1)))
        .isInstanceOf(ApiException.class);
  }
}
