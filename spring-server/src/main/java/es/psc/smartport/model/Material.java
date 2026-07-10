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

/** Catálogo único de materiales (tabla `material`), referenciado por stocks y estancias. */
@Entity
@Table(name = "material")
@Getter
@Setter
@NoArgsConstructor
public class Material {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true)
  private String nombre;

  @Column(nullable = false)
  private String unidad = "ud";

  @Column(name = "stock_minimo")
  private Double stockMinimo;

  @Column(name = "creado_en", insertable = false, updatable = false)
  private OffsetDateTime creadoEn;

  public Material(String nombre, String unidad, Double stockMinimo) {
    this.nombre = nombre;
    this.unidad = unidad != null ? unidad : "ud";
    this.stockMinimo = stockMinimo;
  }
}
