package es.psc.smartport;

import es.psc.smartport.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;

/**
 * Smoke test: arranca el contexto completo de Spring contra el PostgreSQL real
 * de Testcontainers y confirma que las migraciones Flyway (V1 + V2) se aplican
 * sin error. Si esto pasa, la infraestructura de testing está lista.
 */
class SmartportApplicationTests extends AbstractIntegrationTest {

  @Test
  void contextLoads() {
    // El propio arranque del contexto es la aserción.
  }
}
