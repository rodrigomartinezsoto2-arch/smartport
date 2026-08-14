package es.psc.smartport.repository;

import es.psc.smartport.model.Buque;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BuqueRepository extends JpaRepository<Buque, Long> {

  List<Buque> findAllByOrderByNombreAsc();
}
