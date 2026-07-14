package es.psc.smartport.service.impl;

import es.psc.smartport.dto.AlmacenRequest;
import es.psc.smartport.dto.StockRequest;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Almacen;
import es.psc.smartport.model.AlmacenStock;
import es.psc.smartport.model.Material;
import es.psc.smartport.repository.AlmacenRepository;
import es.psc.smartport.repository.AlmacenStockRepository;
import es.psc.smartport.service.MaterialService;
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

/** Tests unitarios del servicio de almacenes (Mockito, sin BD). */
@ExtendWith(MockitoExtension.class)
class AlmacenServiceImplTest {

  @Mock private AlmacenRepository almacenes;
  @Mock private AlmacenStockRepository stocks;
  @Mock private MaterialService materiales;

  private AlmacenServiceImpl service() {
    return new AlmacenServiceImpl(almacenes, stocks, materiales);
  }

  private Almacen almacen() {
    Almacen a = new Almacen();
    a.setId(1L);
    a.setNombre("Almacén A");
    a.setTipo("Cubierto");
    return a;
  }

  private Material material() {
    Material m = new Material("Cereal", "t", 500.0);
    m.setId(3L);
    return m;
  }

  @Test
  @DisplayName("crear: vuelca los campos del request")
  void crear_vuelcaCampos() {
    when(almacenes.save(any(Almacen.class))).thenAnswer(inv -> inv.getArgument(0));

    service().crear(new AlmacenRequest("Almacén A", "Cubierto", "Muelle"));

    ArgumentCaptor<Almacen> captor = ArgumentCaptor.forClass(Almacen.class);
    verify(almacenes).save(captor.capture());
    assertThat(captor.getValue().getNombre()).isEqualTo("Almacén A");
    assertThat(captor.getValue().getTipo()).isEqualTo("Cubierto");
  }

  @Test
  @DisplayName("obtener inexistente → notFound")
  void obtenerInexistente_notFound() {
    when(almacenes.findById(99L)).thenReturn(Optional.empty());
    assertThatThrownBy(() -> service().obtener(99L)).isInstanceOf(ApiException.class);
  }

  @Test
  @DisplayName("eliminar inexistente → notFound")
  void eliminarInexistente_notFound() {
    when(almacenes.existsById(99L)).thenReturn(false);
    assertThatThrownBy(() -> service().eliminar(99L)).isInstanceOf(ApiException.class);
  }

  @Test
  @DisplayName("guardarStock: crea la línea si no existe y fija cantidad/mínimo")
  void guardarStock_creaLineaNueva() {
    when(almacenes.findById(1L)).thenReturn(Optional.of(almacen()));
    when(materiales.resolver(null, "Cereal", "t")).thenReturn(material());
    when(stocks.findByAlmacenIdAndMaterialId(1L, 3L)).thenReturn(Optional.empty());
    when(stocks.save(any(AlmacenStock.class))).thenAnswer(inv -> inv.getArgument(0));

    service().guardarStock(1L, new StockRequest(null, "Cereal", 1200.0, 500.0, "t"));

    ArgumentCaptor<AlmacenStock> captor = ArgumentCaptor.forClass(AlmacenStock.class);
    verify(stocks).save(captor.capture());
    assertThat(captor.getValue().getCantidad()).isEqualTo(1200.0);
    assertThat(captor.getValue().getMinimo()).isEqualTo(500.0);
  }

  @Test
  @DisplayName("guardarStock sin material resoluble → badRequest")
  void guardarStock_sinMaterial_badRequest() {
    when(almacenes.findById(1L)).thenReturn(Optional.of(almacen()));
    when(materiales.resolver(null, null, null)).thenReturn(null);

    assertThatThrownBy(() -> service().guardarStock(1L, new StockRequest(null, null, 10.0, null, null)))
        .isInstanceOf(ApiException.class);
    verify(stocks, never()).save(any());
  }

  @Test
  @DisplayName("actualizarStock inexistente → notFound")
  void actualizarStockInexistente_notFound() {
    when(stocks.findById(99L)).thenReturn(Optional.empty());
    assertThatThrownBy(() -> service().actualizarStock(99L, new StockRequest(null, null, 1.0, null, null)))
        .isInstanceOf(ApiException.class);
  }

  @Test
  @DisplayName("listar y obtener mapean a la respuesta")
  void listarYObtener() {
    when(almacenes.findAllByOrderByNombreAsc()).thenReturn(java.util.List.of(almacen()));
    when(almacenes.findById(1L)).thenReturn(Optional.of(almacen()));

    assertThat(service().listar()).hasSize(1);
    assertThat(service().obtener(1L).nombre()).isEqualTo("Almacén A");
  }

  @Test
  @DisplayName("actualizar: cambia los campos del almacén existente")
  void actualizar_cambiaCampos() {
    when(almacenes.findById(1L)).thenReturn(Optional.of(almacen()));
    when(almacenes.save(any(Almacen.class))).thenAnswer(inv -> inv.getArgument(0));

    var res = service().actualizar(1L, new AlmacenRequest("Almacén Z", "Silo", "Muelle Sur"));
    assertThat(res.nombre()).isEqualTo("Almacén Z");
    assertThat(res.tipo()).isEqualTo("Silo");
  }

  @Test
  @DisplayName("actualizarStock existente: fija cantidad y mínimo")
  void actualizarStock_existente() {
    AlmacenStock s = new AlmacenStock();
    s.setId(9L);
    s.setAlmacen(almacen());
    s.setMaterial(material());
    s.setCantidad(100.0);
    when(stocks.findById(9L)).thenReturn(Optional.of(s));
    when(stocks.save(any(AlmacenStock.class))).thenAnswer(inv -> inv.getArgument(0));

    service().actualizarStock(9L, new StockRequest(null, null, 250.0, 80.0, null));
    assertThat(s.getCantidad()).isEqualTo(250.0);
    assertThat(s.getMinimo()).isEqualTo(80.0);
  }
}
