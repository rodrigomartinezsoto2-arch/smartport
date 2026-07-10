package es.psc.smartport.repository;

import es.psc.smartport.model.CampaStock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CampaStockRepository extends JpaRepository<CampaStock, Long> {

  Optional<CampaStock> findByCampaIdAndMaterialId(Long campaId, Long materialId);

  /** Existencias por debajo del stock mínimo del material (las campas no tienen mínimo propio). */
  @Query("""
      select s from CampaStock s
      where s.material.stockMinimo is not null and s.cantidad < s.material.stockMinimo
      """)
  List<CampaStock> findBajoMinimo();
}
