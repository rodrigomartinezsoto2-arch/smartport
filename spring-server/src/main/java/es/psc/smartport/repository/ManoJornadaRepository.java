package es.psc.smartport.repository;

import es.psc.smartport.model.ManoJornada;
import es.psc.smartport.model.TipoMano;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ManoJornadaRepository extends JpaRepository<ManoJornada, Long> {

  Optional<ManoJornada> findByBuqueIdAndJornadaAndTipo(Long buqueId, Integer jornada, TipoMano tipo);
}
