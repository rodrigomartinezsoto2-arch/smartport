package es.psc.smartport.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Base para los tests de integración end-to-end: contexto completo de Spring
 * ({@code @SpringBootTest} con servidor en puerto aleatorio) + PostgreSQL real
 * desechable ({@link TestPostgres}, contenedor Docker efímero) + perfil {@code test}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

  @DynamicPropertySource
  static void datasourceProperties(DynamicPropertyRegistry registry) {
    TestPostgres.register(registry);
  }
}
