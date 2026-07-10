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

/** Maquinaria de descarga (palas/grúas) — tabla `maquinaria`. */
@Entity
@Table(name = "maquinaria")
@Getter
@Setter
@NoArgsConstructor
public class Maquinaria {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.EAGER)
  @JoinColumn(name = "buque_id")
  private Buque buque;

  @Column(nullable = false, unique = true)
  private String codigo;

  @Column(nullable = false)
  private String nombre;

  @Column(nullable = false)
  private String tipo;

  private String ubicacion;
  private String fabricante;
  private String modelo;

  @Column(name = "anio_fab")
  private Integer anioFab;

  @Column(nullable = false)
  private Double horometro = 0.0;

  @Column(name = "ultima_revision")
  private OffsetDateTime ultimaRevision;

  @Column(name = "creado_en", insertable = false, updatable = false)
  private OffsetDateTime creadoEn;
}
