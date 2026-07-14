package es.psc.smartport.service.impl;

import es.psc.smartport.dto.LoginRequest;
import es.psc.smartport.dto.LoginResponse;
import es.psc.smartport.dto.RegisterRequest;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Rol;
import es.psc.smartport.model.Usuario;
import es.psc.smartport.repository.UsuarioRepository;
import es.psc.smartport.service.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Tests unitarios del servicio de usuarios/autenticación (Mockito, sin BD). */
@ExtendWith(MockitoExtension.class)
class UsuarioServiceImplTest {

  private static final String MSG_GENERICO = "Credenciales incorrectas";

  @Mock private UsuarioRepository usuarios;
  @Mock private PasswordEncoder passwordEncoder;
  @Mock private JwtService jwtService;

  private UsuarioServiceImpl service() {
    return new UsuarioServiceImpl(usuarios, passwordEncoder, jwtService);
  }

  private Usuario usuario(boolean activo) {
    Usuario u = new Usuario();
    u.setId(1L);
    u.setEmail("admin@psc.es");
    u.setNombre("Admin Demo");
    u.setPasswordHash("$2a$10$hash");
    u.setRol(Rol.ADMIN);
    u.setActivo(activo);
    return u;
  }

  // ── Login ──────────────────────────────────────────────────

  @Test
  @DisplayName("login correcto → genera token y devuelve el usuario")
  void loginCorrecto_generaToken() {
    when(usuarios.findByEmail("admin@psc.es")).thenReturn(Optional.of(usuario(true)));
    when(passwordEncoder.matches("admin123", "$2a$10$hash")).thenReturn(true);
    when(jwtService.generar(any(Usuario.class))).thenReturn("jwt-token");

    LoginResponse res = service().login(new LoginRequest("Admin@psc.es", "admin123"));

    assertThat(res.token()).isEqualTo("jwt-token");
    assertThat(res.user().email()).isEqualTo("admin@psc.es");
    assertThat(res.user().rol()).isEqualTo(Rol.ADMIN);
  }

  @Test
  @DisplayName("login con email inexistente → mensaje genérico 'Credenciales incorrectas'")
  void loginEmailInexistente_mensajeGenerico() {
    when(usuarios.findByEmail("nadie@psc.es")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().login(new LoginRequest("nadie@psc.es", "loquesea")))
        .isInstanceOf(ApiException.class)
        .hasMessage(MSG_GENERICO);
  }

  @Test
  @DisplayName("login con contraseña incorrecta → MISMO mensaje genérico (no filtra que el email exista)")
  void loginPasswordIncorrecta_mismoMensajeGenerico() {
    when(usuarios.findByEmail("admin@psc.es")).thenReturn(Optional.of(usuario(true)));
    when(passwordEncoder.matches("mala", "$2a$10$hash")).thenReturn(false);

    assertThatThrownBy(() -> service().login(new LoginRequest("admin@psc.es", "mala")))
        .isInstanceOf(ApiException.class)
        .hasMessage(MSG_GENERICO);
  }

  @Test
  @DisplayName("login de usuario inactivo → rechazado con el mensaje genérico")
  void loginUsuarioInactivo_rechazado() {
    when(usuarios.findByEmail("admin@psc.es")).thenReturn(Optional.of(usuario(false)));

    assertThatThrownBy(() -> service().login(new LoginRequest("admin@psc.es", "admin123")))
        .isInstanceOf(ApiException.class)
        .hasMessage(MSG_GENERICO);
    verify(jwtService, never()).generar(any());
  }

  // ── Alta de usuarios ───────────────────────────────────────

  @Test
  @DisplayName("crear con email ya existente → conflict")
  void crearEmailDuplicado_conflict() {
    when(usuarios.existsByEmail("admin@psc.es")).thenReturn(true);

    assertThatThrownBy(() -> service().crear(
        new RegisterRequest("admin@psc.es", "Admin", "secreto", "ADMIN")))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("Ya existe");
  }

  @Test
  @DisplayName("crear usuario nuevo → cifra la contraseña y asigna el rol")
  void crearUsuario_cifraPasswordYAsignaRol() {
    when(usuarios.existsByEmail("nuevo@psc.es")).thenReturn(false);
    when(passwordEncoder.encode("secreto")).thenReturn("$2a$10$cifrada");
    when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

    service().crear(new RegisterRequest("Nuevo@psc.es", "  Nuevo  ", "secreto", "supervisor"));

    ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
    verify(usuarios).save(captor.capture());
    Usuario guardado = captor.getValue();
    assertThat(guardado.getEmail()).isEqualTo("nuevo@psc.es");
    assertThat(guardado.getNombre()).isEqualTo("Nuevo");
    assertThat(guardado.getPasswordHash()).isEqualTo("$2a$10$cifrada");
    assertThat(guardado.getRol()).isEqualTo(Rol.SUPERVISOR);
    assertThat(guardado.getActivo()).isTrue();
  }

  @Test
  @DisplayName("crear con rol inválido → badRequest")
  void crearRolInvalido_badRequest() {
    when(usuarios.existsByEmail("nuevo@psc.es")).thenReturn(false);

    assertThatThrownBy(() -> service().crear(
        new RegisterRequest("nuevo@psc.es", "Nuevo", "secreto", "JEFE")))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("Rol no válido");
  }
}
