package es.psc.smartport.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Expone un {@link Clock} inyectable. En producción es el reloj del sistema; en
 * los tests se puede sustituir por un {@code Clock.fixed(...)} para simular el
 * paso del tiempo de forma determinista (p. ej. en el AlarmWorker).
 */
@Configuration
public class TimeConfig {

  @Bean
  public Clock clock() {
    return Clock.systemDefaultZone();
  }
}
