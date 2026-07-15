package es.psc.smartport.web;

import es.psc.smartport.controller.BuqueController;
import es.psc.smartport.dto.BuqueRequest;
import es.psc.smartport.dto.BuqueResponse;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.EstadoBuque;
import es.psc.smartport.service.BuqueService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Contrato HTTP y seguridad de /api/buques (@WebMvcTest, servicio mockeado). */
@WebMvcTest(BuqueController.class)
@Import(WebSecurityTestConfig.class)
class BuqueControllerWebTest extends AbstractWebMvcTest {

  @MockBean private BuqueService buques;

  private BuqueResponse buque() {
    return new BuqueResponse(1L, "Cabo Peñas", "9345678", "España",
        180.0, 28.0, 10.5, "Cereal", EstadoBuque.OPERATIVO, 4,
        null, null, "Muelle Sur", null, List.of());
  }

  private String buqueJson() {
    return "{\"nombre\":\"Nuevo Buque\",\"imo\":\"9999999\"}";
  }

  // ── Lectura ────────────────────────────────────────────────

  @Test
  @WithMockUser(roles = "OPERARIO")
  @DisplayName("GET /api/buques autenticado → 200 + lista JSON")
  void listar_autenticado_200() throws Exception {
    when(buques.listar()).thenReturn(List.of(buque()));

    mockMvc.perform(get("/api/buques"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].nombre").value("Cabo Peñas"))
        .andExpect(jsonPath("$[0].imo").value("9345678"));
  }

  @Test
  @DisplayName("GET /api/buques sin token → 401 con cuerpo {\"error\":...}")
  void listar_sinToken_401() throws Exception {
    mockMvc.perform(get("/api/buques"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.error").exists());
  }

  @Test
  @WithMockUser(roles = "OPERARIO")
  @DisplayName("GET /api/buques/{id} inexistente → 404 con cuerpo {\"error\":...}")
  void obtenerInexistente_404() throws Exception {
    when(buques.obtener(99L)).thenThrow(ApiException.notFound("Buque no encontrado"));

    mockMvc.perform(get("/api/buques/99"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.error").value("Buque no encontrado"));
  }

  // ── Autorización por rol ───────────────────────────────────

  @Test
  @WithMockUser(roles = "OPERARIO")
  @DisplayName("POST /api/buques como OPERARIO → 403")
  void crear_operario_403() throws Exception {
    mockMvc.perform(post("/api/buques").contentType("application/json").content(buqueJson()))
        .andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(roles = "SUPERVISOR")
  @DisplayName("POST /api/buques como SUPERVISOR con body válido → 201")
  void crear_supervisor_201() throws Exception {
    when(buques.crear(any(BuqueRequest.class))).thenReturn(buque());

    mockMvc.perform(post("/api/buques").contentType("application/json").content(buqueJson()))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.nombre").value("Cabo Peñas"));
  }

  @Test
  @WithMockUser(roles = "SUPERVISOR")
  @DisplayName("POST /api/buques con IMO duplicado (DataIntegrityViolation) → 409 {\"error\"}")
  void crear_imoDuplicado_409() throws Exception {
    when(buques.crear(any(BuqueRequest.class)))
        .thenThrow(new org.springframework.dao.DataIntegrityViolationException("uq imo"));

    mockMvc.perform(post("/api/buques").contentType("application/json").content(buqueJson()))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.error").exists());
  }

  @Test
  @WithMockUser(roles = "SUPERVISOR")
  @DisplayName("POST /api/buques con nombre en blanco → 400 con mensaje de validación")
  void crear_bodyInvalido_400() throws Exception {
    mockMvc.perform(post("/api/buques").contentType("application/json").content("{\"imo\":\"1\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("El nombre es obligatorio"));
  }

  @Test
  @WithMockUser(roles = "SUPERVISOR")
  @DisplayName("DELETE /api/buques/{id} como SUPERVISOR → 403 (solo ADMIN)")
  void eliminar_supervisor_403() throws Exception {
    mockMvc.perform(delete("/api/buques/1"))
        .andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(roles = "ADMIN")
  @DisplayName("DELETE /api/buques/{id} como ADMIN → 200")
  void eliminar_admin_200() throws Exception {
    mockMvc.perform(delete("/api/buques/1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.ok").value(true));
  }

  // ── Resumen: DTO extendido con el estimador (Bloque B) ─────

  @Test
  @WithMockUser(roles = "OPERARIO")
  @DisplayName("GET /api/buques/{id}/resumen serializa los campos del estimador")
  void resumen_serializaEstimacion() throws Exception {
    var fila = new es.psc.smartport.dto.ResumenJornadaDto(1, 1000.0, 900.0)
        .conEstimacion(new es.psc.smartport.dto.EstimacionDto(2000.0, "MATERIAL", 2, 4000.0));
    when(buques.resumen(1L)).thenReturn(List.of(fila));

    mockMvc.perform(get("/api/buques/1/resumen"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].objetivoTon").value(1000.0))
        .andExpect(jsonPath("$[0].ritmoPorMano").value(2000.0))
        .andExpect(jsonPath("$[0].base").value("MATERIAL"))
        .andExpect(jsonPath("$[0].jornadasEstimadas").value(2))
        .andExpect(jsonPath("$[0].objetivoSugeridoPorJornada").value(4000.0));
  }

  @Test
  @WithMockUser(roles = "OPERARIO")
  @DisplayName("GET resumen sin estimación → campos del estimador null, resto intacto")
  void resumen_sinEstimacion_camposNull() throws Exception {
    var fila = new es.psc.smartport.dto.ResumenJornadaDto(1, 1000.0, 900.0)
        .conEstimacion(es.psc.smartport.dto.EstimacionDto.vacia());
    when(buques.resumen(1L)).thenReturn(List.of(fila));

    mockMvc.perform(get("/api/buques/1/resumen"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].objetivoTon").value(1000.0))
        .andExpect(jsonPath("$[0].realTon").value(900.0))
        .andExpect(jsonPath("$[0].jornadasEstimadas").value(org.hamcrest.Matchers.nullValue()))
        .andExpect(jsonPath("$[0].ritmoPorMano").value(org.hamcrest.Matchers.nullValue()));
  }
}
