package es.psc.smartport.service;

import es.psc.smartport.dto.LoginRequest;
import es.psc.smartport.dto.LoginResponse;
import es.psc.smartport.dto.RegisterRequest;
import es.psc.smartport.dto.UsuarioResponse;

import java.util.List;

public interface UsuarioService {

  /** Valida credenciales y devuelve token + datos de usuario. */
  LoginResponse login(LoginRequest req);

  /** Datos del usuario autenticado (GET /api/auth/me). */
  UsuarioResponse obtener(Long id);

  /** Listado de usuarios (solo ADMIN). */
  List<UsuarioResponse> listar();

  /** Alta de usuario (solo ADMIN). */
  UsuarioResponse crear(RegisterRequest req);
}
