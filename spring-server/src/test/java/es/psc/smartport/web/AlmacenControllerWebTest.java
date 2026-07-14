package es.psc.smartport.web;

import es.psc.smartport.controller.AlmacenController;
import es.psc.smartport.dto.AlmacenRequest;
import es.psc.smartport.dto.AlmacenResponse;
import es.psc.smartport.service.AlmacenService;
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

/** Contrato HTTP y seguridad de /api/almacenes (@WebMvcTest). */
@WebMvcTest(AlmacenController.class)
@Import(WebSecurityTestConfig.class)
class AlmacenControllerWebTest extends AbstractWebMvcTest {

  @MockBean private AlmacenService almacenes;

  private AlmacenResponse almacen() {
    return new AlmacenResponse(1L, "Almacén A", "Cubierto", "Muelle", null, List.of());
  }

  @Test
  @WithMockUser(roles = "OPERARIO")
  @DisplayName("GET /api/almacenes autenticado → 200")
  void listar_autenticado_200() throws Exception {
    when(almacenes.listar()).thenReturn(List.of(almacen()));

    mockMvc.perform(get("/api/almacenes"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].nombre").value("Almacén A"));
  }

  @Test
  @DisplayName("GET /api/almacenes sin token → 401")
  void listar_sinToken_401() throws Exception {
    mockMvc.perform(get("/api/almacenes"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @WithMockUser(roles = "OPERARIO")
  @DisplayName("POST /api/almacenes como OPERARIO → 403")
  void crear_operario_403() throws Exception {
    mockMvc.perform(post("/api/almacenes").contentType("application/json")
            .content("{\"nombre\":\"Nuevo\",\"tipo\":\"Cubierto\"}"))
        .andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(roles = "SUPERVISOR")
  @DisplayName("POST /api/almacenes como SUPERVISOR → 201")
  void crear_supervisor_201() throws Exception {
    when(almacenes.crear(any(AlmacenRequest.class))).thenReturn(almacen());

    mockMvc.perform(post("/api/almacenes").contentType("application/json")
            .content("{\"nombre\":\"Almacén A\",\"tipo\":\"Cubierto\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.nombre").value("Almacén A"));
  }

  @Test
  @WithMockUser(roles = "SUPERVISOR")
  @DisplayName("DELETE /api/almacenes/{id} como SUPERVISOR → 403 (solo ADMIN)")
  void eliminar_supervisor_403() throws Exception {
    mockMvc.perform(delete("/api/almacenes/1"))
        .andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(roles = "ADMIN")
  @DisplayName("DELETE /api/almacenes/{id} como ADMIN → 200")
  void eliminar_admin_200() throws Exception {
    mockMvc.perform(delete("/api/almacenes/1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.ok").value(true));
  }
}
