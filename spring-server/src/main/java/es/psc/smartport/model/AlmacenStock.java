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

/** Existencias de un material en un almacén (tabla `almacen_stock`). */
@Entity
@Table(name = "almacen_stock",
    uniqueConstraints = @UniqueConstraint(name = "uq_almacen_stock", columnNames = {"almacen_id", "material_id"}))
@Getter
@Setter
@NoArgsConstructor
public class AlmacenStock {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "almacen_id", nullable = false)
  private Almacen almacen;

  @ManyToOne(fetch = FetchType.EAGER, optional = false)
  @JoinColumn(name = "material_id", nullable = false)
  private Material material;

  @Column(nullable = false)
  private Double cantidad = 0.0;

  private Double minimo;
}
