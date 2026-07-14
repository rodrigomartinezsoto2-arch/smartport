package es.psc.smartport.web;

import es.psc.smartport.controller.AlarmaController;
import es.psc.smartport.dto.AlarmaResumenDto;
import es.psc.smartport.service.AlarmaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Contrato HTTP de /api/alarmas (@WebMvcTest). Solo requieren autenticación. */
@WebMvcTest(AlarmaController.class)
@Import(WebSecurityTestConfig.class)
class AlarmaControllerWebTest extends AbstractWebMvcTest {

  @MockBean private AlarmaService alarmas;

  @Test
  @WithMockUser(roles = "OPERARIO")
  @DisplayName("GET /api/alarmas autenticado → 200")
  void listar_autenticado_200() throws Exception {
    when(alarmas.listar(false)).thenReturn(List.of());

    mockMvc.perform(get("/api/alarmas"))
        .andExpect(status().isOk());
  }

  @Test
  @DisplayName("GET /api/alarmas sin token → 401")
  void listar_sinToken_401() throws Exception {
    mockMvc.perform(get("/api/alarmas"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @WithMockUser(roles = "OPERARIO")
  @DisplayName("GET /api/alarmas/resumen → 200 con conteo por severidad")
  void resumen_200() throws Exception {
    when(alarmas.resumen()).thenReturn(new AlarmaResumenDto(0, 1, 2, 0, 3));

    mockMvc.perform(get("/api/alarmas/resumen"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total").value(3))
        .andExpect(jsonPath("$.ALTA").value(2));
  }
}
