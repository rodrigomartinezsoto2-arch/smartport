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

import java.time.OffsetDateTime;

/** Manos (palas/grúas) asignadas a un buque en una jornada (tabla `mano_jornada`). */
@Entity
@Table(name = "mano_jornada",
    uniqueConstraints = @UniqueConstraint(name = "uq_mano_jornada", columnNames = {"buque_id", "jornada", "tipo"}))
@Getter
@Setter
@NoArgsConstructor
public class ManoJornada {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "buque_id", nullable = false)
  private Buque buque;

  @Column(nullable = false)
  private Integer jornada;

  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  @Column(name = "tipo", columnDefinition = "tipo_mano", nullable = false)
  private TipoMano tipo;

  @Column(nullable = false)
  private Integer cantidad = 0;

  @Column(name = "fecha", insertable = false, updatable = false)
  private OffsetDateTime fecha;
}
