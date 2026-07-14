package es.psc.smartport.web;

import es.psc.smartport.controller.EstanciaController;
import es.psc.smartport.dto.EstanciaPatchRequest;
import es.psc.smartport.dto.EstanciaRequest;
import es.psc.smartport.dto.EstanciaResponse;
import es.psc.smartport.model.EstadoCamion;
import es.psc.smartport.model.TipoCamion;
import es.psc.smartport.service.EstanciaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.mockito.ArgumentCaptor;

/**
 * Contrato HTTP de /api/estancias (@WebMvcTest). Todas las rutas solo requieren
 * autenticación (sin rol), como el backend Node.
 */
@WebMvcTest(EstanciaController.class)
@Import(WebSecurityTestConfig.class)
class EstanciaControllerWebTest extends AbstractWebMvcTest {

  @MockBean private EstanciaService estancias;

  private EstanciaResponse respuesta() {
    return new EstanciaResponse(1L, "1234ABC", 1L, "Cereal", "Cliente",
        TipoCamion.GRANELES, "P1", "B1", "Almacén A", 28000.0, null,
        EstadoCamion.EN_CURSO, null, null, List.of());
  }

  @Test
  @WithMockUser(roles = "OPERARIO")
  @DisplayName("GET /api/estancias autenticado → 200")
  void listar_autenticado_200() throws Exception {
    when(estancias.listar(false)).thenReturn(List.of(respuesta()));

    mockMvc.perform(get("/api/estancias"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].matricula").value("1234ABC"));
  }

  @Test
  @DisplayName("POST /api/estancias sin token → 401")
  void crear_sinToken_401() throws Exception {
    mockMvc.perform(post("/api/estancias").contentType("application/json")
            .content("{\"matricula\":\"1234ABC\"}"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @WithMockUser(roles = "OPERARIO")
  @DisplayName("POST /api/estancias como OPERARIO (sin rol especial) → 201")
  void crear_operario_201() throws Exception {
    when(estancias.crear(any(EstanciaRequest.class))).thenReturn(respuesta());

    mockMvc.perform(post("/api/estancias").contentType("application/json")
            .content("{\"matricula\":\"1234ABC\",\"material\":\"Cereal\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.matricula").value("1234ABC"));
  }

  @Test
  @WithMockUser(roles = "OPERARIO")
  @DisplayName("POST /api/estancias con matrícula en blanco → 400 (validación)")
  void crear_validacion_400() throws Exception {
    mockMvc.perform(post("/api/estancias").contentType("application/json")
            .content("{\"matricula\":\"\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("La matrícula es obligatoria"));
  }

  @Test
  @WithMockUser(roles = "OPERARIO")
  @DisplayName("PATCH /api/estancias/{id}: acepta el estado en minúsculas con espacio y lo reenvía al servicio")
  void patch_estadoMinusculasConEspacio_seAcepta() throws Exception {
    when(estancias.actualizar(eq(1L), any(EstanciaPatchRequest.class))).thenReturn(respuesta());

    mockMvc.perform(patch("/api/estancias/1").contentType("application/json")
            .content("{\"estado\":\"esperando pala\"}"))
        .andExpect(status().isOk());

    ArgumentCaptor<EstanciaPatchRequest> captor = ArgumentCaptor.forClass(EstanciaPatchRequest.class);
    verify(estancias).actualizar(eq(1L), captor.capture());
    // El controller reenvía el texto crudo; la normalización a ESPERANDO_PALA vive en el service.
    org.assertj.core.api.Assertions.assertThat(captor.getValue().estado()).isEqualTo("esperando pala");
  }
}
