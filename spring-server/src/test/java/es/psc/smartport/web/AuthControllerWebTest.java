package es.psc.smartport.web;

import es.psc.smartport.controller.AuthController;
import es.psc.smartport.dto.LoginRequest;
import es.psc.smartport.dto.LoginResponse;
import es.psc.smartport.dto.UsuarioResponse;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Rol;
import es.psc.smartport.service.UsuarioService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Contrato HTTP y seguridad de /api/auth (@WebMvcTest, servicio mockeado). */
@WebMvcTest(AuthController.class)
@Import(WebSecurityTestConfig.class)
class AuthControllerWebTest extends AbstractWebMvcTest {

  @MockBean private UsuarioService usuarios;

  @Test
  @DisplayName("POST /api/auth/login es público (sin token) y devuelve token + usuario")
  void login_publico_200() throws Exception {
    when(usuarios.login(any(LoginRequest.class)))
        .thenReturn(new LoginResponse("jwt-token",
            new UsuarioResponse(1L, "admin@psc.es", "Admin", Rol.ADMIN, true)));

    mockMvc.perform(post("/api/auth/login").contentType("application/json")
            .content("{\"email\":\"admin@psc.es\",\"password\":\"admin123\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.token").value("jwt-token"))
        .andExpect(jsonPath("$.user.email").value("admin@psc.es"));
  }

  @Test
  @DisplayName("POST /api/auth/login con credenciales incorrectas → 401 {\"error\":...}")
  void login_credencialesMalas_401() throws Exception {
    when(usuarios.login(any(LoginRequest.class)))
        .thenThrow(ApiException.unauthorized("Credenciales incorrectas"));

    mockMvc.perform(post("/api/auth/login").contentType("application/json")
            .content("{\"email\":\"x@psc.es\",\"password\":\"mala\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.error").value("Credenciales incorrectas"));
  }

  @Test
  @DisplayName("POST /api/auth/login con email en blanco → 400 (validación)")
  void login_validacion_400() throws Exception {
    mockMvc.perform(post("/api/auth/login").contentType("application/json")
            .content("{\"email\":\"\",\"password\":\"x\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").exists());
  }

  @Test
  @DisplayName("GET /api/auth/usuarios sin token → 401")
  void usuarios_sinToken_401() throws Exception {
    mockMvc.perform(get("/api/auth/usuarios"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @WithMockUser(roles = "SUPERVISOR")
  @DisplayName("GET /api/auth/usuarios como SUPERVISOR → 403 (solo ADMIN)")
  void usuarios_supervisor_403() throws Exception {
    mockMvc.perform(get("/api/auth/usuarios"))
        .andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(roles = "ADMIN")
  @DisplayName("GET /api/auth/usuarios como ADMIN → 200")
  void usuarios_admin_200() throws Exception {
    when(usuarios.listar()).thenReturn(List.of(
        new UsuarioResponse(1L, "admin@psc.es", "Admin", Rol.ADMIN, true)));

    mockMvc.perform(get("/api/auth/usuarios"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].email").value("admin@psc.es"));
  }
}
