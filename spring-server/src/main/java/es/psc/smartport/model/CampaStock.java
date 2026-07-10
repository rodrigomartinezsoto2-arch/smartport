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

/** Existencias de un material en una campa (tabla `campa_stock`). */
@Entity
@Table(name = "campa_stock",
    uniqueConstraints = @UniqueConstraint(name = "uq_campa_stock", columnNames = {"campa_id", "material_id"}))
@Getter
@Setter
@NoArgsConstructor
public class CampaStock {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "campa_id", nullable = false)
  private Campa campa;

  @ManyToOne(fetch = FetchType.EAGER, optional = false)
  @JoinColumn(name = "material_id", nullable = false)
  private Material material;

  @Column(nullable = false)
  private Double cantidad = 0.0;
}
