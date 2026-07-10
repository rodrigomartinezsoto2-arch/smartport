package es.psc.smartport.repository;

import es.psc.smartport.model.Alarma;
import es.psc.smartport.model.TipoAlarma;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface AlarmaRepository extends JpaRepository<Alarma, Long> {

  Optional<Alarma> findByClave(String clave);

  List<Alarma> findByResueltaFalseOrderBySeveridadDescCreadoEnDesc();

  List<Alarma> findAllByOrderBySeveridadDescCreadoEnDesc();

  List<Alarma> findByEstanciaIdAndResueltaFalse(Long estanciaId);

  List<Alarma> findByTipoAndResueltaFalse(TipoAlarma tipo);

  /** Conteo de alarmas activas por severidad, para los badges del dashboard. */
  @Query("select a.severidad, count(a) from Alarma a where a.resuelta = false group by a.severidad")
  List<Object[]> contarActivasPorSeveridad();
}
