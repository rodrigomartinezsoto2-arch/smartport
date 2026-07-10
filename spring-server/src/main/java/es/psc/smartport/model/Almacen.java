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

/** Almacén cubierto (tabla `almacen`). */
@Entity
@Table(name = "almacen")
@Getter
@Setter
@NoArgsConstructor
public class Almacen {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String nombre;

  @Column(nullable = false)
  private String tipo;

  private String ubicacion;

  @Column(name = "creado_en", insertable = false, updatable = false)
  private OffsetDateTime creadoEn;

  @OneToMany(mappedBy = "almacen", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<AlmacenStock> stock = new ArrayList<>();
}
