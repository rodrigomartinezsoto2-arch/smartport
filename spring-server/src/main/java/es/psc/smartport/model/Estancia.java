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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;

/** Paso de un camión por la terminal (tabla `estancia`). */
@Entity
@Table(name = "estancia")
@Getter
@Setter
@NoArgsConstructor
public class Estancia {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String matricula;

  @ManyToOne(fetch = FetchType.EAGER)
  @JoinColumn(name = "material_id")
  private Material material;

  private String cliente;

  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  @Column(name = "tipo", columnDefinition = "tipo_camion", nullable = false)
  private TipoCamion tipo = TipoCamion.GRANELES;

  private String acceso;
  private String bascula;

  /** Nombre del almacén/campa destino (texto libre, como en el backend Node). */
  private String almacen;

  @Column(name = "peso_entrada")
  private Double pesoEntrada;

  @Column(name = "peso_salida")
  private Double pesoSalida;

  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  @Column(name = "estado", columnDefinition = "estado_camion", nullable = false)
  private EstadoCamion estado = EstadoCamion.ENTRANDO;

  @Column(name = "entrada_en", insertable = false, updatable = false)
  private OffsetDateTime entradaEn;

  @Column(name = "salida_en")
  private OffsetDateTime salidaEn;
}
