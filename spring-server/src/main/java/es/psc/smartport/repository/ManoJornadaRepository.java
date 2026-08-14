package es.psc.smartport.repository;

import es.psc.smartport.model.ManoJornada;
import es.psc.smartport.model.TipoMano;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ManoJornadaRepository extends JpaRepository<ManoJornada, Long> {

  Optional<ManoJornada> findByBuqueIdAndJornadaAndTipo(Long buqueId, Integer jornada, TipoMano tipo);

  /** Plantilla completa de manos del buque: con cuántas palas y grúas se planifica cada franja. */
  List<ManoJornada> findByBuqueIdOrderByJornadaAsc(Long buqueId);
}
