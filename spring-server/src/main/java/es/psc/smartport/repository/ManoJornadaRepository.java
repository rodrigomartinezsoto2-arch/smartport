package es.psc.smartport.repository;

import es.psc.smartport.model.ManoJornada;
import es.psc.smartport.model.TipoMano;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ManoJornadaRepository extends JpaRepository<ManoJornada, Long> {

  Optional<ManoJornada> findByBuqueIdAndJornadaAndTipo(Long buqueId, Integer jornada, TipoMano tipo);

  /** Total de manos (palas + grúas) asignadas al buque en su última jornada. 0 si no hay. */
  @Query("""
      SELECT COALESCE(SUM(m.cantidad), 0) FROM ManoJornada m
      WHERE m.buque.id = :buqueId
        AND m.jornada = (SELECT MAX(m2.jornada) FROM ManoJornada m2 WHERE m2.buque.id = :buqueId)
      """)
  long manosUltimaJornada(@Param("buqueId") Long buqueId);
}
