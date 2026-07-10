package es.psc.smartport.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

/** Resolución de un daño (relación 1:1 con inspeccion_zona) — tabla `resolucion`. */
@Entity
@Table(name = "resolucion")
@Getter
@Setter
@NoArgsConstructor
public class Resolucion {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @OneToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "zona_id", nullable = false, unique = true)
  private InspeccionZona zona;

  @ManyToOne(fetch = FetchType.EAGER)
  @JoinColumn(name = "usuario_id")
  private Usuario usuario;

  @Column(nullable = false)
  private String tecnico;

  @Column(nullable = false)
  private OffsetDateTime fecha;

  @Column(columnDefinition = "text")
  private String notas;
}
