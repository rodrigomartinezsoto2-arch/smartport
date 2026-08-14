package es.psc.smartport.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/** Buque atracado en la terminal (tabla `buque`). */
@Entity
@Table(name = "buque")
@Getter
@Setter
@NoArgsConstructor
public class Buque {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String nombre;

  @Column(unique = true)
  private String imo;

  @Column(name = "tipo_carga")
  private String tipoCarga;

  /** Toneladas totales que trae el buque (Transcal). Base de pendiente y % de avance. */
  @Column(name = "total_ton")
  private Double totalTon;

  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  @Column(name = "estado", columnDefinition = "estado_buque", nullable = false)
  private EstadoBuque estado = EstadoBuque.OPERATIVO;

  /** Jornadas trabajadas al día: 3 (06:00–00:00) o 4 (24 h continuas). */
  @Column(name = "jornadas_diarias", nullable = false)
  private Integer jornadasDiarias = 4;

  /** Momento en que arranca la descarga. Origen del calendario de jornadas. */
  @Column(name = "fecha_inicio_descarga")
  private OffsetDateTime fechaInicioDescarga;

  /**
   * Fin planificado, fijado al dar de alta el buque. No se recalcula: es la referencia
   * contra la que se mide la desviación del fin proyectado.
   */
  @Column(name = "fin_previsto")
  private OffsetDateTime finPrevisto;

  /**
   * Fin recalculado con el ritmo real al cerrar cada jornada. NULL mientras no haya
   * ninguna cerrada: sin jornadas cerradas no hay ritmo real que proyectar.
   */
  @Column(name = "fin_proyectado")
  private OffsetDateTime finProyectado;

  @Column(name = "eta_inicio")
  private OffsetDateTime etaInicio;

  @Column(name = "eta_fin")
  private OffsetDateTime etaFin;

  private String muelle;

  @Column(name = "creado_en", insertable = false, updatable = false)
  private OffsetDateTime creadoEn;

  @OneToMany(mappedBy = "buque", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("jornada asc, tipo asc")
  private List<ManoJornada> manos = new ArrayList<>();

  @OneToMany(mappedBy = "buque", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("numero asc")
  private List<Jornada> jornadas = new ArrayList<>();
}
