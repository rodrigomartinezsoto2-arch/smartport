package es.psc.smartport.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Map;

/**
 * Traduce todas las excepciones a un JSON uniforme {"error": "..."} — el mismo
 * formato que usa el errorHandler del backend Node, para no cambiar el frontend.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

  private static ResponseEntity<Map<String, String>> body(HttpStatus status, String message) {
    return ResponseEntity.status(status).body(Map.of("error", message));
  }

  /** Errores de negocio con código HTTP explícito. */
  @ExceptionHandler(ApiException.class)
  public ResponseEntity<Map<String, String>> handleApi(ApiException ex) {
    return body(ex.getStatus(), ex.getMessage());
  }

  /** Fallos de @Valid en DTOs: devolvemos el primer mensaje de validación. */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
    String msg = ex.getBindingResult().getFieldErrors().stream()
        .findFirst()
        .map(FieldError::getDefaultMessage)
        .orElse("Datos no válidos");
    return body(HttpStatus.BAD_REQUEST, msg);
  }

  /**
   * Violación de una restricción de integridad de la BD (p. ej. IMO de buque o
   * stock (almacen,material) duplicados) que el servicio no comprobó antes de
   * insertar. Se traduce a 409 Conflict en vez del 500 genérico.
   */
  @ExceptionHandler(DataIntegrityViolationException.class)
  public ResponseEntity<Map<String, String>> handleDataIntegrity(DataIntegrityViolationException ex) {
    return body(HttpStatus.CONFLICT, "El registro ya existe o viola una restricción de integridad");
  }

  /** @PreAuthorize denegado dentro de un método ya autenticado. */
  @ExceptionHandler(AccessDeniedException.class)
  public ResponseEntity<Map<String, String>> handleAccessDenied(AccessDeniedException ex) {
    return body(HttpStatus.FORBIDDEN, "Sin permisos suficientes");
  }

  /**
   * Ruta que no existe.
   *
   * <p>Como el backend sirve también el frontend estático, una URL sin controlador acaba
   * en el manejador de recursos, que lanza {@link NoResourceFoundException}. Sin este
   * caso caía en la red de seguridad de abajo y la API respondía
   * <em>500 "No static resource api/..."</em> a lo que simplemente no existe.
   */
  @ExceptionHandler(NoResourceFoundException.class)
  public ResponseEntity<Map<String, String>> handleNoResource(NoResourceFoundException ex) {
    return body(HttpStatus.NOT_FOUND, "Recurso no encontrado");
  }

  /** Red de seguridad para cualquier otra excepción no controlada. */
  @ExceptionHandler(Exception.class)
  public ResponseEntity<Map<String, String>> handleGeneric(Exception ex) {
    return body(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage() != null ? ex.getMessage() : "Error interno");
  }
}
