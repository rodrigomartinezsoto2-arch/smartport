package es.psc.smartport.repository;

import es.psc.smartport.model.Maquinaria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MaquinariaRepository extends JpaRepository<Maquinaria, Long> {

  List<Maquinaria> findAllByOrderByCodigoAsc();

  List<Maquinaria> findByBuqueIdOrderByCodigoAsc(Long buqueId);
}
