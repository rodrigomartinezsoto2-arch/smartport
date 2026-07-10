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

import java.time.OffsetDateTime;

/** Intervención de mantenimiento sobre una maquinaria (tabla `intervencion`). */
@Entity
@Table(name = "intervencion")
@Getter
@Setter
@NoArgsConstructor
public class Intervencion {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.EAGER, optional = false)
  @JoinColumn(name = "maquinaria_id", nullable = false)
  private Maquinaria maquinaria;

  @ManyToOne(fetch = FetchType.EAGER, optional = false)
  @JoinColumn(name = "usuario_id", nullable = false)
  private Usuario usuario;

  @Column(nullable = false)
  private String tipo;

  @Column(columnDefinition = "text")
  private String descripcion;

  @Column(name = "hora_inicio")
  private String horaInicio;

  @Column(name = "hora_fin")
  private String horaFin;

  @Column(name = "duracion_min")
  private Integer duracionMin;

  @Column(name = "horas_maq")
  private Double horasMaq;

  @Column(name = "fecha")
  private OffsetDateTime fecha;
}
