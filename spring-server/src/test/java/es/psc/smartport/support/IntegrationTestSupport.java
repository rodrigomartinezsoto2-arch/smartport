package es.psc.smartport.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;

/**
 * Base con utilidades para los tests end-to-end sobre HTTP real
 * ({@link TestRestTemplate}): login que devuelve el token JWT y helpers para
 * lanzar peticiones autenticadas y parsear la respuesta JSON.
 */
public abstract class IntegrationTestSupport extends AbstractIntegrationTest {

  @Autowired protected TestRestTemplate rest;
  @Autowired protected ObjectMapper mapper;

  /**
   * El request factory por defecto de TestRestTemplate no soporta PATCH; usamos
   * el cliente HTTP del JDK (java.net.http), que sí, y no requiere dependencias.
   */
  @BeforeEach
  void configurarClienteConSoportePatch() {
    rest.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
  }

  /** Hace login y devuelve el token JWT. */
  protected String login(String email, String password) {
    String body = "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    ResponseEntity<String> resp = rest.exchange(
        "/api/auth/login", HttpMethod.POST, jsonEntity(body, null), String.class);
    return json(resp.getBody()).get("token").asText();
  }

  protected ResponseEntity<String> get(String url, String token) {
    return rest.exchange(url, HttpMethod.GET, jsonEntity(null, token), String.class);
  }

  protected ResponseEntity<String> post(String url, String body, String token) {
    return rest.exchange(url, HttpMethod.POST, jsonEntity(body, token), String.class);
  }

  protected ResponseEntity<String> patch(String url, String body, String token) {
    return rest.exchange(url, HttpMethod.PATCH, jsonEntity(body, token), String.class);
  }

  protected ResponseEntity<String> delete(String url, String token) {
    return rest.exchange(url, HttpMethod.DELETE, jsonEntity(null, token), String.class);
  }

  protected JsonNode json(String body) {
    try {
      return mapper.readTree(body);
    } catch (Exception e) {
      throw new IllegalStateException("JSON no parseable: " + body, e);
    }
  }

  private HttpEntity<String> jsonEntity(String body, String token) {
    HttpHeaders h = new HttpHeaders();
    h.setContentType(MediaType.APPLICATION_JSON);
    if (token != null) {
      h.setBearerAuth(token);
    }
    return new HttpEntity<>(body, h);
  }
}
