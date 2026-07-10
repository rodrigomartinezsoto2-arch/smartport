package es.psc.smartport.repository;

import es.psc.smartport.model.Campa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CampaRepository extends JpaRepository<Campa, Long> {

  List<Campa> findAllByOrderByNombreAsc();

  Optional<Campa> findFirstByNombreIgnoreCase(String nombre);
}
