package es.psc.smartport.service.impl;

import es.psc.smartport.dto.LoginRequest;
import es.psc.smartport.dto.LoginResponse;
import es.psc.smartport.dto.RegisterRequest;
import es.psc.smartport.dto.UsuarioResponse;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Rol;
import es.psc.smartport.model.Usuario;
import es.psc.smartport.repository.UsuarioRepository;
import es.psc.smartport.service.JwtService;
import es.psc.smartport.service.UsuarioService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UsuarioServiceImpl implements UsuarioService {

  private final UsuarioRepository usuarios;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;

  public UsuarioServiceImpl(UsuarioRepository usuarios, PasswordEncoder passwordEncoder, JwtService jwtService) {
    this.usuarios = usuarios;
    this.passwordEncoder = passwordEncoder;
    this.jwtService = jwtService;
  }

  @Override
  @Transactional(readOnly = true)
  public LoginResponse login(LoginRequest req) {
    String email = req.email().trim().toLowerCase();
    Usuario u = usuarios.findByEmail(email).orElse(null);

    // Mismo mensaje genérico que el backend Node para no filtrar si el email existe.
    if (u == null || Boolean.FALSE.equals(u.getActivo())
        || !passwordEncoder.matches(req.password(), u.getPasswordHash())) {
      throw ApiException.unauthorized("Credenciales incorrectas");
    }

    String token = jwtService.generar(u);
    return new LoginResponse(token, UsuarioResponse.from(u));
  }

  @Override
  @Transactional(readOnly = true)
  public UsuarioResponse obtener(Long id) {
    Usuario u = usuarios.findById(id)
        .orElseThrow(() -> ApiException.notFound("Usuario no encontrado"));
    return UsuarioResponse.from(u);
  }

  @Override
  @Transactional(readOnly = true)
  public List<UsuarioResponse> listar() {
    return usuarios.findAll().stream().map(UsuarioResponse::from).toList();
  }

  @Override
  @Transactional
  public UsuarioResponse crear(RegisterRequest req) {
    String email = req.email().trim().toLowerCase();
    if (usuarios.existsByEmail(email)) {
      throw ApiException.conflict("Ya existe un usuario con ese email");
    }

    Usuario u = new Usuario();
    u.setEmail(email);
    u.setNombre(req.nombre().trim());
    u.setPasswordHash(passwordEncoder.encode(req.password()));
    u.setRol(parseRol(req.rol()));
    u.setActivo(true);

    return UsuarioResponse.from(usuarios.save(u));
  }

  private Rol parseRol(String rol) {
    if (rol == null || rol.isBlank()) {
      return Rol.OPERARIO;
    }
    try {
      return Rol.valueOf(rol.trim().toUpperCase());
    } catch (IllegalArgumentException e) {
      throw ApiException.badRequest("Rol no válido: " + rol);
    }
  }
}
