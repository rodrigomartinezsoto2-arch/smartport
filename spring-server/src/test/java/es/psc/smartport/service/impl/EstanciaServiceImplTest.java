package es.psc.smartport.service.impl;

import es.psc.smartport.dto.EstanciaPatchRequest;
import es.psc.smartport.dto.EstanciaRequest;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Alarma;
import es.psc.smartport.model.Almacen;
import es.psc.smartport.model.AlmacenStock;
import es.psc.smartport.model.Campa;
import es.psc.smartport.model.CampaStock;
import es.psc.smartport.model.EstadoCamion;
import es.psc.smartport.model.Estancia;
import es.psc.smartport.model.Material;
import es.psc.smartport.repository.AlarmaRepository;
import es.psc.smartport.repository.AlmacenRepository;
import es.psc.smartport.repository.AlmacenStockRepository;
import es.psc.smartport.repository.CampaRepository;
import es.psc.smartport.repository.CampaStockRepository;
import es.psc.smartport.repository.EstanciaRepository;
import es.psc.smartport.service.MaterialService;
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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Tests unitarios del servicio de estancias (Mockito, sin BD). */
@ExtendWith(MockitoExtension.class)
class EstanciaServiceImplTest {

  @Mock private EstanciaRepository estancias;
  @Mock private AlarmaRepository alarmas;
  @Mock private MaterialService materiales;
  @Mock private AlmacenRepository almacenes;
  @Mock private AlmacenStockRepository almacenStocks;
  @Mock private CampaRepository campas;
  @Mock private CampaStockRepository campaStocks;

  private EstanciaServiceImpl service() {
    return new EstanciaServiceImpl(estancias, alarmas, materiales, almacenes, almacenStocks, campas, campaStocks);
  }

  private Material material() {
    Material m = new Material("Cereal", "t", 500.0);
    m.setId(1L);
    return m;
  }

  // ── Crear ──────────────────────────────────────────────────

  @Test
  @DisplayName("crear: normaliza la matrícula, resuelve el material y arranca en estado ENTRANDO")
  void crear_normalizaYArrancaEntrando() {
    EstanciaRequest req = new EstanciaRequest(
        "  1234abc ", null, "Cereal", "Cliente", "graneles", "P1", "B1", "Almacén A", 28000.0);
    when(materiales.resolver(null, "Cereal", null)).thenReturn(material());
    when(estancias.save(any(Estancia.class))).thenAnswer(inv -> inv.getArgument(0));
    when(alarmas.findByEstanciaIdAndResueltaFalse(any())).thenReturn(List.of());

    service().crear(req);

    ArgumentCaptor<Estancia> captor = ArgumentCaptor.forClass(Estancia.class);
    verify(estancias).save(captor.capture());
    Estancia guardada = captor.getValue();
    assertThat(guardada.getMatricula()).isEqualTo("1234ABC");
    assertThat(guardada.getEstado()).isEqualTo(EstadoCamion.ENTRANDO);
    verify(materiales).resolver(null, "Cereal", null);
  }

  // ── Cierre de estancia ─────────────────────────────────────

  @Test
  @DisplayName("cerrar con destino = almacén existente: incrementa el stock con la diferencia de pesadas y resuelve alarmas")
  void cerrar_incrementaStockAlmacenYResuelveAlarmas() {
    Estancia est = new Estancia();
    est.setId(5L);
    est.setMaterial(material());
    est.setAlmacen("Almacén A");
    est.setPesoEntrada(30000.0);
    est.setSalidaEn(null); // abierta

    Almacen almacen = new Almacen();
    almacen.setId(2L);
    almacen.setNombre("Almacén A");
    AlmacenStock stock = new AlmacenStock();
    stock.setId(9L);
    stock.setAlmacen(almacen);
    stock.setMaterial(material());
    stock.setCantidad(1000.0);

    Alarma alarmaActiva = new Alarma();
    alarmaActiva.setId(3L);
    alarmaActiva.setResuelta(false);
    alarmaActiva.setEstancia(est);

    when(estancias.findById(5L)).thenReturn(Optional.of(est));
    when(estancias.save(any(Estancia.class))).thenAnswer(inv -> inv.getArgument(0));
    when(alarmas.findByEstanciaIdAndResueltaFalse(5L)).thenReturn(List.of(alarmaActiva));
    when(almacenes.findFirstByNombreIgnoreCase("Almacén A")).thenReturn(Optional.of(almacen));
    when(almacenStocks.findByAlmacenIdAndMaterialId(2L, 1L)).thenReturn(Optional.of(stock));

    // PATCH: pesada de salida + salida "now"
    EstanciaPatchRequest patch = new EstanciaPatchRequest(
        null, null, null, null, null, null, null, null, null, 6000.0, "now");
    service().actualizar(5L, patch);

    // Stock incrementado con |30000 - 6000| = 24000
    ArgumentCaptor<AlmacenStock> stockCaptor = ArgumentCaptor.forClass(AlmacenStock.class);
    verify(almacenStocks).save(stockCaptor.capture());
    assertThat(stockCaptor.getValue().getCantidad()).isEqualTo(25000.0);

    // Alarma resuelta
    assertThat(alarmaActiva.getResuelta()).isTrue();
    verify(alarmas).save(alarmaActiva);
  }

  @Test
  @DisplayName("cerrar con destino = campa existente: incrementa el stock de la campa")
  void cerrar_incrementaStockCampa() {
    Estancia est = new Estancia();
    est.setId(6L);
    est.setMaterial(material());
    est.setAlmacen("Campa Norte");
    est.setPesoEntrada(20000.0);

    Campa campa = new Campa();
    campa.setId(4L);
    campa.setNombre("Campa Norte");
    CampaStock stock = new CampaStock();
    stock.setCampa(campa);
    stock.setMaterial(material());
    stock.setCantidad(500.0);

    when(estancias.findById(6L)).thenReturn(Optional.of(est));
    when(estancias.save(any(Estancia.class))).thenAnswer(inv -> inv.getArgument(0));
    when(alarmas.findByEstanciaIdAndResueltaFalse(6L)).thenReturn(List.of());
    when(almacenes.findFirstByNombreIgnoreCase("Campa Norte")).thenReturn(Optional.empty());
    when(campas.findFirstByNombreIgnoreCase("Campa Norte")).thenReturn(Optional.of(campa));
    when(campaStocks.findByCampaIdAndMaterialId(4L, 1L)).thenReturn(Optional.of(stock));

    EstanciaPatchRequest patch = new EstanciaPatchRequest(
        null, null, null, null, null, null, null, null, null, 5000.0, "now");
    service().actualizar(6L, patch);

    ArgumentCaptor<CampaStock> captor = ArgumentCaptor.forClass(CampaStock.class);
    verify(campaStocks).save(captor.capture());
    assertThat(captor.getValue().getCantidad()).isEqualTo(500.0 + 15000.0);
  }

  @Test
  @DisplayName("cerrar con destino que no coincide con nada: no toca stock y no falla")
  void cerrar_destinoDesconocido_noTocaStock() {
    Estancia est = new Estancia();
    est.setId(7L);
    est.setMaterial(material());
    est.setAlmacen("Destino inexistente");
    est.setPesoEntrada(10000.0);

    when(estancias.findById(7L)).thenReturn(Optional.of(est));
    when(estancias.save(any(Estancia.class))).thenAnswer(inv -> inv.getArgument(0));
    when(alarmas.findByEstanciaIdAndResueltaFalse(7L)).thenReturn(List.of());
    when(almacenes.findFirstByNombreIgnoreCase("Destino inexistente")).thenReturn(Optional.empty());
    when(campas.findFirstByNombreIgnoreCase("Destino inexistente")).thenReturn(Optional.empty());

    EstanciaPatchRequest patch = new EstanciaPatchRequest(
        null, null, null, null, null, null, null, null, null, 2000.0, "now");
    service().actualizar(7L, patch);

    verify(almacenStocks, never()).save(any());
    verify(campaStocks, never()).save(any());
  }

  @Test
  @DisplayName("actualizar sin registrar salida: no toca stock ni resuelve alarmas")
  void actualizarSinSalida_noEfectosDeCierre() {
    Estancia est = new Estancia();
    est.setId(8L);
    est.setMaterial(material());
    est.setAlmacen("Almacén A");
    est.setPesoEntrada(10000.0);

    when(estancias.findById(8L)).thenReturn(Optional.of(est));
    when(estancias.save(any(Estancia.class))).thenAnswer(inv -> inv.getArgument(0));
    when(alarmas.findByEstanciaIdAndResueltaFalse(8L)).thenReturn(List.of());

    EstanciaPatchRequest patch = new EstanciaPatchRequest(
        "BASCULANDO", null, null, null, null, null, null, null, null, null, null);
    service().actualizar(8L, patch);

    verify(almacenStocks, never()).save(any());
    verify(alarmas, never()).save(any());
    assertThat(est.getEstado()).isEqualTo(EstadoCamion.BASCULANDO);
  }

  @Test
  @DisplayName("obtener estancia inexistente → ApiException notFound")
  void obtenerInexistente_lanzaNotFound() {
    when(estancias.findById(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().obtener(99L))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("no encontrada");
  }

  @Test
  @DisplayName("eliminar estancia inexistente → ApiException notFound")
  void eliminarInexistente_lanzaNotFound() {
    when(estancias.existsById(99L)).thenReturn(false);

    assertThatThrownBy(() -> service().eliminar(99L))
        .isInstanceOf(ApiException.class);
    verify(estancias, never()).deleteById(anyLong());
  }

  @Test
  @DisplayName("listar(false) usa activas; listar(true) todas")
  void listar_segunTodas() {
    Estancia e = new Estancia();
    e.setId(1L);
    e.setMatricula("1234ABC");
    when(estancias.findBySalidaEnIsNullOrderByEntradaEnDesc()).thenReturn(List.of(e));
    when(estancias.findAllByOrderByEntradaEnDesc()).thenReturn(List.of(e, e));
    when(alarmas.findByEstanciaIdAndResueltaFalse(any())).thenReturn(List.of());

    assertThat(service().listar(false)).hasSize(1);
    assertThat(service().listar(true)).hasSize(2);
  }

  @Test
  @DisplayName("obtener estancia existente → la mapea con sus alarmas activas")
  void obtenerExistente_mapea() {
    Estancia e = new Estancia();
    e.setId(1L);
    e.setMatricula("1234ABC");
    when(estancias.findById(1L)).thenReturn(Optional.of(e));
    when(alarmas.findByEstanciaIdAndResueltaFalse(1L)).thenReturn(List.of());

    assertThat(service().obtener(1L).matricula()).isEqualTo("1234ABC");
  }
}
