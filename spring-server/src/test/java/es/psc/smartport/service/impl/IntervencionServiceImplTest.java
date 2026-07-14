package es.psc.smartport.service.impl;

import es.psc.smartport.dto.IntervencionRequest;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Intervencion;
import es.psc.smartport.model.Maquinaria;
import es.psc.smartport.model.Usuario;
import es.psc.smartport.repository.IntervencionRepository;
import es.psc.smartport.repository.MaquinariaRepository;
import es.psc.smartport.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Tests unitarios del servicio de intervenciones (Mockito, sin BD). */
@ExtendWith(MockitoExtension.class)
class IntervencionServiceImplTest {

  @Mock private IntervencionRepository intervenciones;
  @Mock private MaquinariaRepository maquinaria;
  @Mock private UsuarioRepository usuarios;

  private IntervencionServiceImpl service() {
    return new IntervencionServiceImpl(intervenciones, maquinaria, usuarios);
  }

  private IntervencionRequest req() {
    return new IntervencionRequest(1L, "PREVENTIVO", "Cambio de aceite",
        "08:00", "09:30", 90, 5000.0, null);
  }

  private Maquinaria maquina() {
    Maquinaria m = new Maquinaria();
    m.setId(1L);
    m.setCodigo("PALA-01");
    m.setNombre("Pala 1");
    m.setTipo("Pala");
    return m;
  }

  private Usuario usuario() {
    Usuario u = new Usuario();
    u.setId(2L);
    u.setNombre("Operario");
    return u;
  }

  @Test
  @DisplayName("crear: asocia maquinaria y usuario (token) y guarda")
  void crear_asociaYGuarda() {
    when(maquinaria.findById(1L)).thenReturn(Optional.of(maquina()));
    when(usuarios.findById(2L)).thenReturn(Optional.of(usuario()));
    when(intervenciones.save(any(Intervencion.class))).thenAnswer(inv -> inv.getArgument(0));

    service().crear(req(), 2L);

    ArgumentCaptor<Intervencion> captor = ArgumentCaptor.forClass(Intervencion.class);
    verify(intervenciones).save(captor.capture());
    Intervencion i = captor.getValue();
    assertThat(i.getTipo()).isEqualTo("PREVENTIVO");
    assertThat(i.getMaquinaria().getId()).isEqualTo(1L);
    assertThat(i.getUsuario().getId()).isEqualTo(2L);
    assertThat(i.getFecha()).isNotNull();
  }

  @Test
  @DisplayName("crear con maquinaria inexistente → badRequest")
  void crear_maquinariaInexistente_badRequest() {
    when(maquinaria.findById(1L)).thenReturn(Optional.empty());
    assertThatThrownBy(() -> service().crear(req(), 2L)).isInstanceOf(ApiException.class);
  }

  @Test
  @DisplayName("crear con usuario (token) inexistente → unauthorized")
  void crear_usuarioInexistente_unauthorized() {
    when(maquinaria.findById(1L)).thenReturn(Optional.of(maquina()));
    when(usuarios.findById(999L)).thenReturn(Optional.empty());
    assertThatThrownBy(() -> service().crear(req(), 999L)).isInstanceOf(ApiException.class);
  }

  @Test
  @DisplayName("actualizar: cambia la maquinaria si llega otra distinta")
  void actualizar_cambiaMaquinaria() {
    Intervencion existente = new Intervencion();
    existente.setId(5L);
    existente.setMaquinaria(maquina());
    Maquinaria otra = new Maquinaria();
    otra.setId(7L);
    otra.setCodigo("GRUA-01");
    otra.setNombre("Grúa");
    otra.setTipo("Grúa");

    when(intervenciones.findById(5L)).thenReturn(Optional.of(existente));
    when(maquinaria.findById(7L)).thenReturn(Optional.of(otra));
    when(intervenciones.save(any(Intervencion.class))).thenAnswer(inv -> inv.getArgument(0));

    IntervencionRequest cambio = new IntervencionRequest(7L, "CORRECTIVO", null, null, null, null, null, null);
    service().actualizar(5L, cambio);

    assertThat(existente.getMaquinaria().getId()).isEqualTo(7L);
    assertThat(existente.getTipo()).isEqualTo("CORRECTIVO");
  }

  @Test
  @DisplayName("eliminar inexistente → notFound")
  void eliminarInexistente_notFound() {
    when(intervenciones.existsById(99L)).thenReturn(false);
    assertThatThrownBy(() -> service().eliminar(99L)).isInstanceOf(ApiException.class);
  }

  @Test
  @DisplayName("listar por maquinaria y obtener mapean a la respuesta")
  void listarYObtener() {
    Intervencion i = new Intervencion();
    i.setId(5L);
    i.setMaquinaria(maquina());
    i.setUsuario(usuario());
    i.setTipo("PREVENTIVO");
    when(intervenciones.findByMaquinariaIdOrderByFechaDesc(org.mockito.ArgumentMatchers.eq(1L), any()))
        .thenReturn(java.util.List.of(i));
    when(intervenciones.findById(5L)).thenReturn(Optional.of(i));

    assertThat(service().listar(1L, 0)).hasSize(1);
    assertThat(service().obtener(5L).tipo()).isEqualTo("PREVENTIVO");
  }
}
