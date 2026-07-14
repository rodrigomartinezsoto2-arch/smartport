package es.psc.smartport.service.impl;

import es.psc.smartport.dto.CampaRequest;
import es.psc.smartport.dto.StockRequest;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Campa;
import es.psc.smartport.model.CampaStock;
import es.psc.smartport.model.Material;
import es.psc.smartport.repository.CampaRepository;
import es.psc.smartport.repository.CampaStockRepository;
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

/** Tests unitarios del servicio de campas (Mockito, sin BD). */
@ExtendWith(MockitoExtension.class)
class CampaServiceImplTest {

  @Mock private CampaRepository campas;
  @Mock private CampaStockRepository stocks;
  @Mock private MaterialService materiales;

  private CampaServiceImpl service() {
    return new CampaServiceImpl(campas, stocks, materiales);
  }

  private Campa campa() {
    Campa c = new Campa();
    c.setId(1L);
    c.setNombre("Campa Norte");
    return c;
  }

  private Material material() {
    Material m = new Material("Chatarra", "t", 250.0);
    m.setId(4L);
    return m;
  }

  @Test
  @DisplayName("crear: vuelca los campos del request")
  void crear_vuelcaCampos() {
    when(campas.save(any(Campa.class))).thenAnswer(inv -> inv.getArgument(0));

    service().crear(new CampaRequest("Campa Norte", "Zona Norte", 5000));

    ArgumentCaptor<Campa> captor = ArgumentCaptor.forClass(Campa.class);
    verify(campas).save(captor.capture());
    assertThat(captor.getValue().getNombre()).isEqualTo("Campa Norte");
    assertThat(captor.getValue().getCapacidad()).isEqualTo(5000);
  }

  @Test
  @DisplayName("guardarStock: crea la línea si no existe y fija la cantidad")
  void guardarStock_creaLineaNueva() {
    when(campas.findById(1L)).thenReturn(Optional.of(campa()));
    when(materiales.resolver(4L, null, null)).thenReturn(material());
    when(stocks.findByCampaIdAndMaterialId(1L, 4L)).thenReturn(Optional.empty());
    when(stocks.save(any(CampaStock.class))).thenAnswer(inv -> inv.getArgument(0));

    service().guardarStock(1L, new StockRequest(4L, null, 800.0, null, null));

    ArgumentCaptor<CampaStock> captor = ArgumentCaptor.forClass(CampaStock.class);
    verify(stocks).save(captor.capture());
    assertThat(captor.getValue().getCantidad()).isEqualTo(800.0);
  }

  @Test
  @DisplayName("guardarStock sin material resoluble → badRequest")
  void guardarStock_sinMaterial_badRequest() {
    when(campas.findById(1L)).thenReturn(Optional.of(campa()));
    when(materiales.resolver(null, null, null)).thenReturn(null);

    assertThatThrownBy(() -> service().guardarStock(1L, new StockRequest(null, null, 10.0, null, null)))
        .isInstanceOf(ApiException.class);
    verify(stocks, never()).save(any());
  }

  @Test
  @DisplayName("eliminar inexistente → notFound")
  void eliminarInexistente_notFound() {
    when(campas.existsById(99L)).thenReturn(false);
    assertThatThrownBy(() -> service().eliminar(99L)).isInstanceOf(ApiException.class);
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
    when(campas.findAllByOrderByNombreAsc()).thenReturn(java.util.List.of(campa()));
    when(campas.findById(1L)).thenReturn(Optional.of(campa()));

    assertThat(service().listar()).hasSize(1);
    assertThat(service().obtener(1L).nombre()).isEqualTo("Campa Norte");
  }

  @Test
  @DisplayName("actualizar: cambia los campos de la campa existente")
  void actualizar_cambiaCampos() {
    when(campas.findById(1L)).thenReturn(Optional.of(campa()));
    when(campas.save(any(Campa.class))).thenAnswer(inv -> inv.getArgument(0));

    var res = service().actualizar(1L, new CampaRequest("Campa Sur", "Zona Sur", 4000));
    assertThat(res.nombre()).isEqualTo("Campa Sur");
    assertThat(res.capacidad()).isEqualTo(4000);
  }

  @Test
  @DisplayName("actualizarStock existente: fija la cantidad")
  void actualizarStock_existente() {
    CampaStock s = new CampaStock();
    s.setId(9L);
    s.setCampa(campa());
    s.setMaterial(material());
    s.setCantidad(100.0);
    when(stocks.findById(9L)).thenReturn(Optional.of(s));
    when(stocks.save(any(CampaStock.class))).thenAnswer(inv -> inv.getArgument(0));

    service().actualizarStock(9L, new StockRequest(null, null, 700.0, null, null));
    assertThat(s.getCantidad()).isEqualTo(700.0);
  }
}
