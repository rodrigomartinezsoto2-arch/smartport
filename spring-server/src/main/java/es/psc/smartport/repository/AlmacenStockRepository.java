package es.psc.smartport.repository;

import es.psc.smartport.model.AlmacenStock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface AlmacenStockRepository extends JpaRepository<AlmacenStock, Long> {

  Optional<AlmacenStock> findByAlmacenIdAndMaterialId(Long almacenId, Long materialId);

  /**
   * Existencias por debajo del mínimo. El umbral es el {@code minimo} de la fila
   * y, si no lo tiene, el {@code stockMinimo} del material.
   */
  @Query("""
      select s from AlmacenStock s
      where (s.minimo is not null and s.cantidad < s.minimo)
         or (s.minimo is null and s.material.stockMinimo is not null and s.cantidad < s.material.stockMinimo)
      """)
  List<AlmacenStock> findBajoMinimo();
}
