package es.psc.smartport.web;

import es.psc.smartport.config.CorsConfig;
import es.psc.smartport.config.JwtAuthFilter;
import es.psc.smartport.config.SecurityConfig;
import org.springframework.context.annotation.Import;

/**
 * Reúne la configuración de seguridad real para importarla en los
 * {@code @WebMvcTest}: cadena de filtros + reglas por ruta (SecurityConfig,
 * que además activa @EnableMethodSecurity para los @PreAuthorize), filtro JWT
 * y CORS. Se importa con {@code @Import(WebSecurityTestConfig.class)}.
 */
@Import({SecurityConfig.class, JwtAuthFilter.class, CorsConfig.class})
public class WebSecurityTestConfig {
}
