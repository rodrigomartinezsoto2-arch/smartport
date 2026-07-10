package es.psc.smartport.controller;

import es.psc.smartport.dto.AuthUser;
import es.psc.smartport.dto.LoginRequest;
import es.psc.smartport.dto.LoginResponse;
import es.psc.smartport.dto.RegisterRequest;
import es.psc.smartport.dto.UsuarioResponse;
import es.psc.smartport.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Endpoints de autenticación. Rutas idénticas al backend Node para no tocar el
 * frontend React:
 *   POST /api/auth/login       (público)
 *   GET  /api/auth/me          (autenticado)
 *   GET  /api/auth/usuarios     (solo ADMIN)
 *   POST /api/auth/usuarios     (solo ADMIN) — alta de usuario ("register")
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

  private final UsuarioService usuarioService;

  public AuthController(UsuarioService usuarioService) {
    this.usuarioService = usuarioService;
  }

  @PostMapping("/login")
  public LoginResponse login(@Valid @RequestBody LoginRequest req) {
    return usuarioService.login(req);
  }

  @GetMapping("/me")
  public UsuarioResponse me(@AuthenticationPrincipal AuthUser me) {
    return usuarioService.obtener(me.id());
  }

  @GetMapping("/usuarios")
  @PreAuthorize("hasRole('ADMIN')")
  public List<UsuarioResponse> usuarios() {
    return usuarioService.listar();
  }

  @PostMapping("/usuarios")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<UsuarioResponse> crear(@Valid @RequestBody RegisterRequest req) {
    return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.crear(req));
  }
}
