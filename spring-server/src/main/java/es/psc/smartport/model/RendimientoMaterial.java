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

import java.time.OffsetDateTime;

/**
 * Rendimiento típico de una jornada de un material (tabla {@code rendimiento_material}).
 *
 * <p>Es la base del objetivo: las toneladas que sale una jornada de este material
 * trabajada con {@code palasReferencia} palas y {@code gruasReferencia} grúas. El
 * objetivo de una jornada concreta se obtiene escalando esta base por las manos que
 * realmente lleva frente a las de referencia.
 *
 * <p>Una referencia a 0 significa que el material no usa ese tipo de mano, y entonces
 * esa dimensión no escala nada.
 */
@Entity
@Table(name = "rendimiento_material")
@Getter
@Setter
@NoArgsConstructor
public class RendimientoMaterial {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** Material, en la misma nomenclatura que {@code buque.tipo_carga}. */
  @Column(nullable = false, unique = true)
  private String material;

  @Column(name = "t_jornada_base", nullable = false)
  private Double tJornadaBase;

  @Column(name = "gruas_referencia", nullable = false)
  private Integer gruasReferencia = 0;

  @Column(name = "palas_referencia", nullable = false)
  private Integer palasReferencia = 0;

  /** Jornadas históricas promediadas. Pocas muestras = base poco fiable. */
  @Column(name = "n_muestras", nullable = false)
  private Integer nMuestras = 0;

  /** HISTORICO (media de jornadas cerradas) o MANUAL (introducido a mano). */
  @Column(nullable = false)
  private String fuente = "HISTORICO";

  @Column(name = "actualizado_en", insertable = false, updatable = false)
  private OffsetDateTime actualizadoEn;
}
