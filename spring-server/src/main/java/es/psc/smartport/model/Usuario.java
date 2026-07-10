package es.psc.smartport.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;

/**
 * Usuario del sistema (tabla `usuario`).
 *
 * El campo {@code rol} se mapea contra el tipo enum NATIVO de PostgreSQL `rol`
 * mediante {@link SqlTypes#NAMED_ENUM}, que es la forma que Hibernate 6 ofrece
 * para leer/escribir enums nombrados de Postgres sin castings manuales.
 *
 * {@code creadoEn} lo rellena la BD ({@code DEFAULT now()}), por eso es de solo
 * lectura (insertable/updatable = false).
 */
@Entity
@Table(name = "usuario")
@Getter
@Setter
@NoArgsConstructor
public class Usuario {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true)
  private String email;

  @Column(nullable = false)
  private String nombre;

  @Column(name = "password_hash", nullable = false)
  private String passwordHash;

  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  @Column(name = "rol", columnDefinition = "rol", nullable = false)
  private Rol rol = Rol.OPERARIO;

  @Column(nullable = false)
  private Boolean activo = true;

  @Column(name = "creado_en", insertable = false, updatable = false)
  private OffsetDateTime creadoEn;
}
