package es.psc.smartport.repository;

import es.psc.smartport.model.Estancia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EstanciaRepository extends JpaRepository<Estancia, Long> {

  /** Estancias activas (camión aún dentro de la terminal). */
  List<Estancia> findBySalidaEnIsNullOrderByEntradaEnDesc();

  List<Estancia> findAllByOrderByEntradaEnDesc();
}
