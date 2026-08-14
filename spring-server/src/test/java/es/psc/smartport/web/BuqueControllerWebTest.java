package es.psc.smartport.web;

import es.psc.smartport.controller.BuqueController;
import es.psc.smartport.dto.BuqueRequest;
import es.psc.smartport.dto.BuqueResponse;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.dto.SeguimientoBuqueDto;
import es.psc.smartport.model.EstadoBuque;
import es.psc.smartport.service.BuqueService;
import es.psc.smartport.service.JornadaService;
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
  @MockBean private JornadaService jornadas;

  private BuqueResponse buque() {
    return new BuqueResponse(1L, "Cabo Peñas", "9345678", "Cereal", 25000.0,
        EstadoBuque.OPERATIVO, 4,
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

  // ── Seguimiento ────────────────────────────────────────────
  //
  // El endpoint /resumen y su estimador lineal se retiraron: el único modelo de
  // rendimiento es ahora el decreciente de ObjetivoJornadaService, y el seguimiento
  // del buque sale por /seguimiento, que es lo que se contrasta aquí.

  private SeguimientoBuqueDto seguimiento() {
    return new SeguimientoBuqueDto(
        1L, "Cabo Peñas", "Cereal", 25000.0, 4, null,
        5000.0, 20000.0, 20.0, false,
        4L, 1250.0, 16,
        null, null, 2, "RETRASADO", null, null,
        null, List.of());
  }

  @Test
  @WithMockUser(roles = "OPERARIO")
  @DisplayName("GET /api/buques/{id}/seguimiento autenticado → 200 + avance y ritmo")
  void seguimiento_autenticado_200() throws Exception {
    when(jornadas.seguimiento(1L)).thenReturn(seguimiento());

    mockMvc.perform(get("/api/buques/1/seguimiento"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.descargadoT").value(5000.0))
        .andExpect(jsonPath("$.ritmoRealT").value(1250.0))
        .andExpect(jsonPath("$.jornadasRestantes").value(16))
        .andExpect(jsonPath("$.nivelDesviacion").value("RETRASADO"));
  }

  @Test
  @DisplayName("GET /api/buques/{id}/seguimiento sin token → 401 con cuerpo {\"error\":...}")
  void seguimiento_sinToken_401() throws Exception {
    mockMvc.perform(get("/api/buques/1/seguimiento"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.error").exists());
  }
}
