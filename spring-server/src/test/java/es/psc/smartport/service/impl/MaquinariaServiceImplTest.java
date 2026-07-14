package es.psc.smartport.service.impl;

import es.psc.smartport.dto.MaquinariaRequest;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Buque;
import es.psc.smartport.model.Maquinaria;
import es.psc.smartport.repository.BuqueRepository;
import es.psc.smartport.repository.IntervencionRepository;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/** Tests unitarios del servicio de maquinaria (Mockito, sin BD). */
@ExtendWith(MockitoExtension.class)
class MaquinariaServiceImplTest {

  @Mock private MaquinariaRepository maquinaria;
  @Mock private BuqueRepository buques;
  @Mock private IntervencionRepository intervenciones;

  private MaquinariaServiceImpl service() {
    return new MaquinariaServiceImpl(maquinaria, buques, intervenciones);
  }

  private MaquinariaRequest req(Long buqueId) {
    return new MaquinariaRequest(buqueId, "PALA-01", "Pala 1", "Pala",
        "Muelle", "Cat", "966M", 2019, 5000.0, null);
  }

  @Test
  @DisplayName("crear sin buque: horómetro del request, buque nulo")
  void crear_sinBuque() {
    when(maquinaria.save(any(Maquinaria.class))).thenAnswer(inv -> inv.getArgument(0));

    service().crear(req(null));

    ArgumentCaptor<Maquinaria> captor = ArgumentCaptor.forClass(Maquinaria.class);
    org.mockito.Mockito.verify(maquinaria).save(captor.capture());
    assertThat(captor.getValue().getCodigo()).isEqualTo("PALA-01");
    assertThat(captor.getValue().getHorometro()).isEqualTo(5000.0);
    assertThat(captor.getValue().getBuque()).isNull();
  }

  @Test
  @DisplayName("crear con buqueId válido: asocia el buque")
  void crear_conBuque() {
    Buque b = new Buque();
    b.setId(2L);
    b.setNombre("Cabo Peñas");
    when(buques.findById(2L)).thenReturn(Optional.of(b));
    when(maquinaria.save(any(Maquinaria.class))).thenAnswer(inv -> inv.getArgument(0));

    service().crear(req(2L));

    ArgumentCaptor<Maquinaria> captor = ArgumentCaptor.forClass(Maquinaria.class);
    org.mockito.Mockito.verify(maquinaria).save(captor.capture());
    assertThat(captor.getValue().getBuque()).isSameAs(b);
  }

  @Test
  @DisplayName("crear con buqueId inexistente → badRequest")
  void crear_buqueInexistente_badRequest() {
    when(buques.findById(99L)).thenReturn(Optional.empty());
    assertThatThrownBy(() -> service().crear(req(99L))).isInstanceOf(ApiException.class);
  }

  @Test
  @DisplayName("obtener: incluye las intervenciones de la maquinaria")
  void obtener_incluyeIntervenciones() {
    Maquinaria m = new Maquinaria();
    m.setId(1L);
    m.setCodigo("PALA-01");
    m.setNombre("Pala 1");
    m.setTipo("Pala");
    when(maquinaria.findById(1L)).thenReturn(Optional.of(m));
    when(intervenciones.findByMaquinariaIdOrderByFechaDesc(eq(1L), any())).thenReturn(List.of());

    assertThat(service().obtener(1L)).isNotNull();
  }

  @Test
  @DisplayName("eliminar inexistente → notFound")
  void eliminarInexistente_notFound() {
    when(maquinaria.existsById(99L)).thenReturn(false);
    assertThatThrownBy(() -> service().eliminar(99L)).isInstanceOf(ApiException.class);
  }

  @Test
  @DisplayName("listar mapea a la respuesta")
  void listar_mapea() {
    Maquinaria m = new Maquinaria();
    m.setId(1L);
    m.setCodigo("PALA-01");
    m.setNombre("Pala 1");
    m.setTipo("Pala");
    when(maquinaria.findAllByOrderByCodigoAsc()).thenReturn(List.of(m));

    assertThat(service().listar()).hasSize(1);
  }

  @Test
  @DisplayName("actualizar: aplica los cambios y quita el buque si buqueId es null")
  void actualizar_aplicaCambios() {
    Maquinaria m = new Maquinaria();
    m.setId(1L);
    Buque b = new Buque();
    b.setId(9L);
    m.setBuque(b);
    when(maquinaria.findById(1L)).thenReturn(Optional.of(m));
    when(maquinaria.save(any(Maquinaria.class))).thenAnswer(inv -> inv.getArgument(0));

    service().actualizar(1L, req(null));
    assertThat(m.getCodigo()).isEqualTo("PALA-01");
    assertThat(m.getBuque()).isNull();
  }
}
