package es.psc.smartport.support;

import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Base para los tests de repositorio: solo la capa JPA ({@code @DataJpaTest})
 * contra el PostgreSQL real desechable ({@link TestPostgres}). {@code replace = NONE}
 * evita que Spring sustituya el datasource por una BD embebida — queremos el
 * Postgres real (Flyway aplica V1/V2, validando también las migraciones).
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
public abstract class AbstractRepositoryTest {

  @DynamicPropertySource
  static void datasourceProperties(DynamicPropertyRegistry registry) {
    TestPostgres.register(registry);
  }
}
