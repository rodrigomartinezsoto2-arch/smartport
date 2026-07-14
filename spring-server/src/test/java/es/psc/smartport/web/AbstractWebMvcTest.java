package es.psc.smartport.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.psc.smartport.service.JwtService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Base para los tests de la capa web ({@code @WebMvcTest} + MockMvc). Cada
 * subclase declara su propio {@code @WebMvcTest(XController.class)} y
 * {@code @Import(WebSecurityTestConfig.class)} para cargar la seguridad real
 * (SecurityConfig + filtro JWT + CORS) y así poder verificar los @PreAuthorize.
 *
 * <p>{@link JwtService} se mockea: en estos tests la autenticación se simula con
 * {@code @WithMockUser}/post-procesadores de spring-security-test, no con tokens
 * reales, así que el filtro JWT no llega a parsear nada.
 */
@ActiveProfiles("test")
public abstract class AbstractWebMvcTest {

  @Autowired protected MockMvc mockMvc;
  @Autowired protected ObjectMapper objectMapper;

  @MockBean protected JwtService jwtService;
}
