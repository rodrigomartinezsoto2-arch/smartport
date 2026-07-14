package es.psc.smartport.support;

import org.springframework.test.context.DynamicPropertyRegistry;

import java.io.IOException;
import java.net.ServerSocket;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

/**
 * PostgreSQL real y desechable para los tests de repositorio e integración,
 * arrancado con el <b>CLI de Docker</b> ({@code docker run}) una sola vez por JVM
 * y reutilizado por todos los tests (patrón singleton). Se elimina solo
 * ({@code --rm} + shutdown hook) al terminar.
 *
 * <p><b>Por qué el CLI y no Testcontainers:</b> en esta máquina Docker Engine 29
 * (API 1.54) responde HTTP 400 al cliente <em>docker-java</em> que empaqueta
 * Testcontainers 1.x (incompatibilidad del framing sobre el named pipe de
 * Windows; reproducido con docker-java 3.3.6, 3.4.2 y forzando API 1.44). El CLI
 * de Docker, en cambio, funciona perfectamente. Este helper conserva TODO lo que
 * pide el plan de testing — PostgreSQL real con enums nativos y arrays TEXT[],
 * migraciones Flyway reales, contenedor efímero por ejecución, cero H2 — sin
 * depender del cliente Java roto. Ver TESTING.md.
 *
 * <p>Requisito: Docker en marcha y la imagen {@code postgres:16-alpine}
 * disponible (la misma de docker-compose).
 */
public final class TestPostgres {

  private static final String IMAGE = "postgres:16-alpine";
  private static final String DB = "smartport";
  private static final String USER = "smartport";
  private static final String PASSWORD = "smartport123";

  private static final int PORT;
  private static final String CONTAINER_ID;
  private static final String JDBC_URL;

  static {
    PORT = freePort();
    CONTAINER_ID = startContainer(PORT);
    JDBC_URL = "jdbc:postgresql://localhost:" + PORT + "/" + DB + "?currentSchema=spring";
    Runtime.getRuntime().addShutdownHook(new Thread(TestPostgres::stopContainer));
    waitUntilReady();
  }

  private TestPostgres() {
  }

  /**
   * Inyecta la conexión al contenedor. {@code currentSchema=spring} en la URL
   * garantiza que se resuelvan tanto las tablas como los TIPOS enum nativos, que
   * viven en el esquema {@code spring} que crea Flyway.
   */
  public static void register(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", () -> JDBC_URL);
    registry.add("spring.datasource.username", () -> USER);
    registry.add("spring.datasource.password", () -> PASSWORD);
    registry.add("spring.flyway.schemas", () -> "spring");
    registry.add("spring.flyway.default-schema", () -> "spring");
  }

  private static int freePort() {
    try (ServerSocket s = new ServerSocket(0)) {
      return s.getLocalPort();
    } catch (IOException e) {
      throw new IllegalStateException("No se pudo reservar un puerto libre", e);
    }
  }

  private static String startContainer(int port) {
    try {
      Process p = new ProcessBuilder(
          "docker", "run", "-d", "--rm",
          "-e", "POSTGRES_DB=" + DB,
          "-e", "POSTGRES_USER=" + USER,
          "-e", "POSTGRES_PASSWORD=" + PASSWORD,
          "-p", port + ":5432",
          IMAGE)
          .redirectErrorStream(true)
          .start();
      String out = new String(p.getInputStream().readAllBytes()).trim();
      if (!p.waitFor(120, TimeUnit.SECONDS) || p.exitValue() != 0) {
        throw new IllegalStateException("`docker run` falló (¿Docker en marcha?): " + out);
      }
      String[] lines = out.split("\\R");
      return lines[lines.length - 1].trim(); // última línea = id del contenedor
    } catch (IOException | InterruptedException e) {
      throw new IllegalStateException(
          "No se pudo arrancar PostgreSQL con el CLI de Docker. ¿Está Docker en marcha?", e);
    }
  }

  private static void waitUntilReady() {
    Instant deadline = Instant.now().plus(Duration.ofSeconds(60));
    String probeUrl = "jdbc:postgresql://localhost:" + PORT + "/" + DB; // sin schema aún
    Exception last = null;
    while (Instant.now().isBefore(deadline)) {
      try (Connection c = DriverManager.getConnection(probeUrl, USER, PASSWORD)) {
        if (c.isValid(2)) {
          return;
        }
      } catch (Exception e) {
        last = e;
        sleep(500);
      }
    }
    stopContainer();
    throw new IllegalStateException("El PostgreSQL de test no aceptó conexiones a tiempo", last);
  }

  private static void stopContainer() {
    if (CONTAINER_ID == null || CONTAINER_ID.isBlank()) {
      return;
    }
    try {
      new ProcessBuilder("docker", "stop", CONTAINER_ID)
          .redirectErrorStream(true)
          .start()
          .waitFor(30, TimeUnit.SECONDS);
    } catch (IOException | InterruptedException ignored) {
      // best-effort: --rm elimina el contenedor al pararse
    }
  }

  private static void sleep(long ms) {
    try {
      Thread.sleep(ms);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
