package es.psc.smartport.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;

/**
 * Alarma del sistema (tabla `alarma`). El campo {@code clave} es único y sirve
 * para deduplicar alarmas activas del mismo origen (patrón upsert-por-clave).
 * {@code actualizadaEn} lo mantiene un trigger en la BD.
 */
@Entity
@Table(name = "alarma")
@Getter
@Setter
@NoArgsConstructor
public class Alarma {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(unique = true)
  private String clave;

  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  @Column(name = "tipo", columnDefinition = "tipo_alarma", nullable = false)
  private TipoAlarma tipo;

  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  @Column(name = "severidad", columnDefinition = "severidad_alarma", nullable = false)
  private SeveridadAlarma severidad;

  @Column(nullable = false)
  private String titulo;

  @Column(columnDefinition = "text")
  private String descripcion;

  private String origen;

  @ManyToOne(fetch = FetchType.EAGER)
  @JoinColumn(name = "estancia_id")
  private Estancia estancia;

  @ManyToOne(fetch = FetchType.EAGER)
  @JoinColumn(name = "maquinaria_id")
  private Maquinaria maquinaria;

  @Column(nullable = false)
  private Boolean reconocida = false;

  @Column(nullable = false)
  private Boolean resuelta = false;

  @Column(name = "creado_en", insertable = false, updatable = false)
  private OffsetDateTime creadoEn;

  @Column(name = "actualizada_en", insertable = false, updatable = false)
  private OffsetDateTime actualizadaEn;
}
