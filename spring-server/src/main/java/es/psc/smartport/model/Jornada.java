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
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;

/**
 * Jornada de descarga de un buque (tabla {@code jornada}).
 *
 * <p>No hay medición en tiempo real: durante el turno solo existe el objetivo. Las
 * toneladas reales aparecen únicamente cuando alguien cierra la jornada e introduce el
 * dato a mano, y ese es el momento en que la jornada empieza a contar para el ritmo.
 */
@Entity
@Table(name = "jornada",
    uniqueConstraints = {
        @UniqueConstraint(name = "uq_jornada_numero", columnNames = {"buque_id", "numero"}),
        @UniqueConstraint(name = "uq_jornada_franja", columnNames = {"buque_id", "fecha", "franja_horaria"})
    })
@Getter
@Setter
@NoArgsConstructor
public class Jornada {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "buque_id", nullable = false)
  private Buque buque;

  /** Ordinal dentro de la descarga del buque (1..N), no el índice de franja del día. */
  @Column(nullable = false)
  private Integer numero;

  /** Fecha operativa. Ojo: noche y madrugada terminan ya en el día natural siguiente. */
  @Column(nullable = false)
  private LocalDate fecha;

  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  @Column(name = "franja_horaria", columnDefinition = "franja_horaria", nullable = false)
  private FranjaHoraria franjaHoraria;

  @Column(nullable = false)
  private Integer palas = 0;

  @Column(nullable = false)
  private Integer gruas = 0;

  /**
   * true si las manos las declaró una persona (ajustándolas o al cerrar la jornada).
   * Un cambio en la plantilla del buque no las sobrescribe; false = vienen del plan.
   */
  @Column(name = "manos_fijadas", nullable = false)
  private boolean manosFijadas = false;

  /** Objetivo calculado desde el rendimiento del material y las manos de esta jornada. */
  @Column(name = "objetivo_t")
  private Double objetivoT;

  /** Toneladas reales. NULL mientras la jornada no se cierra. */
  @Column(name = "real_t")
  private Double realT;

  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  @Column(name = "estado", columnDefinition = "estado_jornada", nullable = false)
  private EstadoJornada estado = EstadoJornada.PLANIFICADA;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "cerrada_por")
  private Usuario cerradaPor;

  @Column(name = "cerrada_en")
  private OffsetDateTime cerradaEn;

  /** Nota de relevo para el turno siguiente, escrita al cerrar. Texto libre. */
  @Column(name = "nota", columnDefinition = "text")
  private String nota;

  /** Momento en que arranca la franja de esta jornada. */
  public LocalDateTime inicio() {
    return franjaHoraria.inicioEn(fecha);
  }

  /** Momento en que termina la franja de esta jornada. */
  public LocalDateTime fin() {
    return franjaHoraria.finEn(fecha);
  }

  public boolean estaCerrada() {
    return estado == EstadoJornada.CERRADA;
  }

  /** Cumplimiento en % sobre el objetivo. null si falta el real o el objetivo es 0. */
  public Double cumplimientoPct() {
    if (realT == null || objetivoT == null || objetivoT <= 0) return null;
    return Math.round(realT / objetivoT * 1000.0) / 10.0;
  }
}
