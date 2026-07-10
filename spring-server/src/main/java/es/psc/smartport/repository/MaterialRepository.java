package es.psc.smartport.repository;

import es.psc.smartport.model.Material;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MaterialRepository extends JpaRepository<Material, Long> {

  List<Material> findAllByOrderByNombreAsc();

  Optional<Material> findByNombreIgnoreCase(String nombre);
}
