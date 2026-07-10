package es.psc.smartport.repository;

import es.psc.smartport.model.Intervencion;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IntervencionRepository extends JpaRepository<Intervencion, Long> {

  List<Intervencion> findByMaquinariaIdOrderByFechaDesc(Long maquinariaId, Pageable pageable);

  List<Intervencion> findAllByOrderByFechaDesc(Pageable pageable);
}
