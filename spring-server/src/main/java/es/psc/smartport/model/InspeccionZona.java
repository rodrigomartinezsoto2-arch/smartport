package es.psc.smartport.model;

import jakarta.persistence.CascadeType;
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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.List;

/** Zona/daño concreto dentro de una inspección (tabla `inspeccion_zona`). */
@Entity
@Table(name = "inspeccion_zona")
@Getter
@Setter
@NoArgsConstructor
public class InspeccionZona {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "inspeccion_id", nullable = false)
  private Inspeccion inspeccion;

  @ManyToOne(fetch = FetchType.EAGER)
  @JoinColumn(name = "maquinaria_id")
  private Maquinaria maquinaria;

  @Column(nullable = false)
  private String zona;

  @JdbcTypeCode(SqlTypes.ARRAY)
  @Column(name = "partes", columnDefinition = "text[]")
  private List<String> partes = new ArrayList<>();

  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  @Column(name = "severidad", columnDefinition = "severidad_dano", nullable = false)
  private SeveridadDano severidad;

  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  @Column(name = "estado", columnDefinition = "estado_dano", nullable = false)
  private EstadoDano estado = EstadoDano.ABIERTO;

  private String hora;

  @Column(columnDefinition = "text")
  private String notas;

  @OneToOne(mappedBy = "zona", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
  private Resolucion resolucion;
}
