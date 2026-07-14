package es.psc.smartport.service.impl;

import es.psc.smartport.dto.MaterialRequest;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Material;
import es.psc.smartport.repository.MaterialRepository;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Tests unitarios del catálogo de materiales (Mockito, sin BD). */
@ExtendWith(MockitoExtension.class)
class MaterialServiceImplTest {

  @Mock private MaterialRepository materiales;

  private MaterialServiceImpl service() {
    return new MaterialServiceImpl(materiales);
  }

  private Material material(long id, String nombre) {
    Material m = new Material(nombre, "t", 500.0);
    m.setId(id);
    return m;
  }

  @Test
  @DisplayName("resolver por id → devuelve el material existente")
  void resolverPorId_devuelveExistente() {
    when(materiales.findById(1L)).thenReturn(Optional.of(material(1L, "Cereal")));

    Material res = service().resolver(1L, null, null);

    assertThat(res.getNombre()).isEqualTo("Cereal");
    verify(materiales, never()).save(any());
  }

  @Test
  @DisplayName("resolver por id inexistente → notFound")
  void resolverPorIdInexistente_notFound() {
    when(materiales.findById(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().resolver(99L, null, null))
        .isInstanceOf(ApiException.class);
  }

  @Test
  @DisplayName("resolver por nombre existente → lo reutiliza (no crea uno nuevo)")
  void resolverPorNombreExistente_reutiliza() {
    when(materiales.findByNombreIgnoreCase("Cereal")).thenReturn(Optional.of(material(1L, "Cereal")));

    Material res = service().resolver(null, " Cereal ", null);

    assertThat(res.getId()).isEqualTo(1L);
    verify(materiales, never()).save(any());
  }

  @Test
  @DisplayName("resolver por nombre inexistente → lo crea en el catálogo")
  void resolverPorNombreNuevo_loCrea() {
    when(materiales.findByNombreIgnoreCase("Azufre")).thenReturn(Optional.empty());
    when(materiales.save(any(Material.class))).thenAnswer(inv -> inv.getArgument(0));

    Material res = service().resolver(null, "Azufre", "t");

    ArgumentCaptor<Material> captor = ArgumentCaptor.forClass(Material.class);
    verify(materiales).save(captor.capture());
    assertThat(captor.getValue().getNombre()).isEqualTo("Azufre");
    assertThat(res.getNombre()).isEqualTo("Azufre");
  }

  @Test
  @DisplayName("resolver sin id ni nombre → devuelve null (estancia sin material)")
  void resolverSinDatos_devuelveNull() {
    assertThat(service().resolver(null, null, null)).isNull();
    assertThat(service().resolver(null, "  ", null)).isNull();
  }

  @Test
  @DisplayName("crear material con nombre ya existente → conflict")
  void crearNombreDuplicado_conflict() {
    when(materiales.findByNombreIgnoreCase("Cereal")).thenReturn(Optional.of(material(1L, "Cereal")));

    assertThatThrownBy(() -> service().crear(new MaterialRequest("Cereal", "t", 500.0)))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("Ya existe");
  }
}
