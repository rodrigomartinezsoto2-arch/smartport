package es.psc.smartport.repository;

import es.psc.smartport.model.Resolucion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ResolucionRepository extends JpaRepository<Resolucion, Long> {

  Optional<Resolucion> findByZonaId(Long zonaId);
}
