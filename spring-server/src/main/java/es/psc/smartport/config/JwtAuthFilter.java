package es.psc.smartport.config;

import es.psc.smartport.dto.AuthUser;
import es.psc.smartport.model.Rol;
import es.psc.smartport.service.JwtService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Lee el header "Authorization: Bearer <token>", verifica el JWT y coloca un
 * {@link AuthUser} como principal con la autoridad ROLE_<rol> para que funcionen
 * los @PreAuthorize. Si no hay token o es inválido, deja la petición sin
 * autenticar (el entry point de SecurityConfig responderá 401 si hacía falta).
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

  private final JwtService jwtService;

  public JwtAuthFilter(JwtService jwtService) {
    this.jwtService = jwtService;
  }

  @Override
  protected void doFilterInternal(@NonNull HttpServletRequest request,
                                  @NonNull HttpServletResponse response,
                                  @NonNull FilterChain filterChain) throws ServletException, IOException {

    String header = request.getHeader("Authorization");

    if (header != null && header.startsWith("Bearer ")
        && SecurityContextHolder.getContext().getAuthentication() == null) {
      String token = header.substring(7);
      try {
        Claims claims = jwtService.parse(token);
        Rol rol = Rol.valueOf(claims.get("rol", String.class));
        AuthUser principal = new AuthUser(
            claims.get("id", Number.class).longValue(),
            claims.getSubject(),
            claims.get("nombre", String.class),
            rol);

        var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()));
        var auth = new UsernamePasswordAuthenticationToken(principal, null, authorities);
        auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(auth);
      } catch (Exception ignored) {
        // Token inválido/expirado: seguimos sin autenticación.
        SecurityContextHolder.clearContext();
      }
    }

    filterChain.doFilter(request, response);
  }
}
