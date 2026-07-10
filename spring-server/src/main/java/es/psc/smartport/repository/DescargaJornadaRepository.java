package es.psc.smartport.repository;

import es.psc.smartport.model.DescargaJornada;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DescargaJornadaRepository extends JpaRepository<DescargaJornada, Long> {

  List<DescargaJornada> findByBuqueIdOrderByJornadaAsc(Long buqueId);

  Optional<DescargaJornada> findByBuqueIdAndFechaAndJornada(Long buqueId, LocalDate fecha, Integer jornada);
}
