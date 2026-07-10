package es.psc.smartport.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/** Campa (zona de acopio a la intemperie) — tabla `campa`. */
@Entity
@Table(name = "campa")
@Getter
@Setter
@NoArgsConstructor
public class Campa {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String nombre;

  private String zona;
  private Integer capacidad;

  @Column(name = "creado_en", insertable = false, updatable = false)
  private OffsetDateTime creadoEn;

  @OneToMany(mappedBy = "campa", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<CampaStock> stock = new ArrayList<>();
}
