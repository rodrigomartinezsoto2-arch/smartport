package es.psc.smartport.service.impl;

import es.psc.smartport.dto.InspeccionRequest;
import es.psc.smartport.dto.InspeccionZonaRequest;
import es.psc.smartport.dto.ResolucionRequest;
import es.psc.smartport.dto.ResolverZonaResponse;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Buque;
import es.psc.smartport.model.EstadoDano;
import es.psc.smartport.model.Inspeccion;
import es.psc.smartport.model.InspeccionZona;
import es.psc.smartport.model.Resolucion;
import es.psc.smartport.model.SeveridadDano;
import es.psc.smartport.model.Usuario;
import es.psc.smartport.repository.BuqueRepository;
import es.psc.smartport.repository.InspeccionRepository;
import es.psc.smartport.repository.InspeccionZonaRepository;
import es.psc.smartport.repository.MaquinariaRepository;
import es.psc.smartport.repository.ResolucionRepository;
import es.psc.smartport.repository.UsuarioRepository;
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

/** Tests unitarios del servicio de inspecciones (Mockito, sin BD). */
@ExtendWith(MockitoExtension.class)
class InspeccionServiceImplTest {

  @Mock private InspeccionRepository inspecciones;
  @Mock private InspeccionZonaRepository zonas;
  @Mock private ResolucionRepository resoluciones;
  @Mock private BuqueRepository buques;
  @Mock private UsuarioRepository usuarios;
  @Mock private MaquinariaRepository maquinaria;

  private InspeccionServiceImpl service() {
    return new InspeccionServiceImpl(inspecciones, zonas, resoluciones, buques, usuarios, maquinaria);
  }

  private Buque buque() {
    Buque b = new Buque();
    b.setId(1L);
    b.setNombre("Cabo Peñas");
    return b;
  }

  private Usuario usuario() {
    Usuario u = new Usuario();
    u.setId(2L);
    u.setNombre("Supervisor");
    return u;
  }

  // ── Crear ──────────────────────────────────────────────────

  @Test
  @DisplayName("crear inspección con zonas anidadas → persiste inspección + N zonas en estado ABIERTO")
  void crearConZonas_persisteZonas() {
    when(buques.findById(1L)).thenReturn(Optional.of(buque()));
    when(usuarios.findById(2L)).thenReturn(Optional.of(usuario()));
    when(inspecciones.save(any(Inspeccion.class))).thenAnswer(inv -> inv.getArgument(0));

    InspeccionRequest req = new InspeccionRequest(1L, "Inspección llegada", List.of(
        new InspeccionZonaRequest("Casco de proa", List.of("Amura", "Roda"), "MODERADO", "09:15", "óxido", null),
        new InspeccionZonaRequest("Bodega 2", List.of("Fondo"), "LEVE", "09:40", null, null)));

    service().crear(req, 2L);

    ArgumentCaptor<Inspeccion> captor = ArgumentCaptor.forClass(Inspeccion.class);
    verify(inspecciones).save(captor.capture());
    Inspeccion guardada = captor.getValue();
    assertThat(guardada.getZonas()).hasSize(2);
    assertThat(guardada.getZonas()).allSatisfy(z -> {
      assertThat(z.getEstado()).isEqualTo(EstadoDano.ABIERTO);
      assertThat(z.getInspeccion()).isSameAs(guardada);
    });
    assertThat(guardada.getZonas().get(0).getSeveridad()).isEqualTo(SeveridadDano.MODERADO);
  }

  @Test
  @DisplayName("crear con buque inexistente → badRequest")
  void crearBuqueInexistente_badRequest() {
    when(buques.findById(99L)).thenReturn(Optional.empty());

    InspeccionRequest req = new InspeccionRequest(99L, "X", List.of());
    assertThatThrownBy(() -> service().crear(req, 2L)).isInstanceOf(ApiException.class);
  }

  @Test
  @DisplayName("crear con usuario (token) inexistente → unauthorized")
  void crearUsuarioInexistente_unauthorized() {
    when(buques.findById(1L)).thenReturn(Optional.of(buque()));
    when(usuarios.findById(999L)).thenReturn(Optional.empty());

    InspeccionRequest req = new InspeccionRequest(1L, "X", List.of());
    assertThatThrownBy(() -> service().crear(req, 999L)).isInstanceOf(ApiException.class);
  }

  @Test
  @DisplayName("crear zona sin severidad → badRequest (severidad obligatoria)")
  void crearZonaSinSeveridad_badRequest() {
    when(buques.findById(1L)).thenReturn(Optional.of(buque()));
    when(usuarios.findById(2L)).thenReturn(Optional.of(usuario()));

    InspeccionRequest req = new InspeccionRequest(1L, "X", List.of(
        new InspeccionZonaRequest("Casco", List.of("Amura"), null, "09:00", null, null)));
    assertThatThrownBy(() -> service().crear(req, 2L))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("severidad");
  }

  // ── Resolver zona ──────────────────────────────────────────

  @Test
  @DisplayName("resolver zona → pasa a RESUELTO y crea la resolución 1:1 con técnico/fecha")
  void resolverZona_creaResolucionYMarcaResuelto() {
    InspeccionZona zona = new InspeccionZona();
    zona.setId(10L);
    zona.setZona("Casco");
    zona.setSeveridad(SeveridadDano.GRAVE);
    zona.setEstado(EstadoDano.ABIERTO);

    when(zonas.findById(10L)).thenReturn(Optional.of(zona));
    when(resoluciones.findByZonaId(10L)).thenReturn(Optional.empty());
    when(resoluciones.save(any(Resolucion.class))).thenAnswer(inv -> inv.getArgument(0));
    when(zonas.save(any(InspeccionZona.class))).thenAnswer(inv -> inv.getArgument(0));
    when(usuarios.findById(2L)).thenReturn(Optional.of(usuario()));

    ResolucionRequest req = new ResolucionRequest("Equipo A", null, "Reparado");
    ResolverZonaResponse res = service().resolverZona(10L, req, 2L);

    assertThat(zona.getEstado()).isEqualTo(EstadoDano.RESUELTO);
    ArgumentCaptor<Resolucion> captor = ArgumentCaptor.forClass(Resolucion.class);
    verify(resoluciones).save(captor.capture());
    Resolucion guardada = captor.getValue();
    assertThat(guardada.getTecnico()).isEqualTo("Equipo A");
    assertThat(guardada.getZona()).isSameAs(zona);
    assertThat(guardada.getFecha()).isNotNull();
    assertThat(res.resolucion().tecnico()).isEqualTo("Equipo A");
  }

  @Test
  @DisplayName("resolver zona inexistente → notFound")
  void resolverZonaInexistente_notFound() {
    when(zonas.findById(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().resolverZona(99L, new ResolucionRequest("T", null, null), 2L))
        .isInstanceOf(ApiException.class);
  }
}
