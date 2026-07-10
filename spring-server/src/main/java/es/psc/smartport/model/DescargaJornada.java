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

import java.time.LocalDate;

/**
 * Avance de descarga por jornada (tabla `descarga_jornada`).
 * Alimenta el gráfico del dashboard "real vs objetivo por jornada".
 */
@Entity
@Table(name = "descarga_jornada",
    uniqueConstraints = @UniqueConstraint(name = "uq_descarga_jornada", columnNames = {"buque_id", "fecha", "jornada"}))
@Getter
@Setter
@NoArgsConstructor
public class DescargaJornada {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "buque_id", nullable = false)
  private Buque buque;

  @Column(nullable = false)
  private Integer jornada;

  @Column(nullable = false)
  private LocalDate fecha;

  @Column(name = "objetivo_ton")
  private Double objetivoTon;

  @Column(name = "real_ton")
  private Double realTon;
}
