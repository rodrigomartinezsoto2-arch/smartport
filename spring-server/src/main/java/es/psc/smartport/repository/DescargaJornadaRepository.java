package es.psc.smartport.repository;

import es.psc.smartport.model.DescargaJornada;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DescargaJornadaRepository extends JpaRepository<DescargaJornada, Long> {

  List<DescargaJornada> findByBuqueIdOrderByJornadaAsc(Long buqueId);

  Optional<DescargaJornada> findByBuqueIdAndFechaAndJornada(Long buqueId, LocalDate fecha, Integer jornada);

  /**
   * Ritmo histórico por material (tipo_carga del buque): suma de toneladas reales
   * descargadas y suma de manos empleadas, unidas por (buque, jornada). Las manos
   * se agregan primero por (buque, jornada) para no multiplicar {@code real_ton}
   * al unir con las varias filas PALA/GRUA. Solo cuenta jornadas con
   * {@code real_ton > 0} y manos > 0.
   *
   * @return filas [material (String), sumReal (Number), sumManos (Number)]
   */
  @Query(nativeQuery = true, value = """
      SELECT b.tipo_carga AS material,
             SUM(dj.real_ton) AS sum_real,
             SUM(m.manos)     AS sum_manos
      FROM descarga_jornada dj
      JOIN (SELECT buque_id, jornada, SUM(cantidad) AS manos
            FROM mano_jornada GROUP BY buque_id, jornada) m
        ON m.buque_id = dj.buque_id AND m.jornada = dj.jornada
      JOIN buque b ON b.id = dj.buque_id
      WHERE dj.real_ton > 0 AND m.manos > 0
      GROUP BY b.tipo_carga
      """)
  List<Object[]> ritmoPorMaterial();
}
