package es.psc.smartport.repository;

import es.psc.smartport.model.Inspeccion;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InspeccionRepository extends JpaRepository<Inspeccion, Long> {

  List<Inspeccion> findByBuqueIdOrderByFechaDesc(Long buqueId, Pageable pageable);

  List<Inspeccion> findAllByOrderByFechaDesc(Pageable pageable);

  List<Inspeccion> findByBuqueIdOrderByFechaDesc(Long buqueId);
}
