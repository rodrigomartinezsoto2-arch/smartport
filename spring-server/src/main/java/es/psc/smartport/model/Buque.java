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

  private String bandera;
  private Double eslora;
  private Double manga;
  private Double calado;

  @Column(name = "tipo_carga")
  private String tipoCarga;

  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  @Column(name = "estado", columnDefinition = "estado_buque", nullable = false)
  private EstadoBuque estado = EstadoBuque.OPERATIVO;

  @Column(name = "jornadas_diarias", nullable = false)
  private Integer jornadasDiarias = 4;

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
  @OrderBy("jornada asc")
  private List<DescargaJornada> descargas = new ArrayList<>();
}
