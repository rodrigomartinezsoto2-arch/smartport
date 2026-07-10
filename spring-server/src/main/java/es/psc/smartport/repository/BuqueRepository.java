package es.psc.smartport.repository;

import es.psc.smartport.model.Buque;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BuqueRepository extends JpaRepository<Buque, Long> {

  List<Buque> findAllByOrderByNombreAsc();

  Optional<Buque> findByImo(String imo);
}
