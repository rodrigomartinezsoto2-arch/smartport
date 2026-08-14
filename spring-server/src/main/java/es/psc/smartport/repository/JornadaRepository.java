package es.psc.smartport.repository;

import es.psc.smartport.model.EstadoJornada;
import es.psc.smartport.model.FranjaHoraria;
import es.psc.smartport.model.Jornada;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface JornadaRepository extends JpaRepository<Jornada, Long> {

  List<Jornada> findByBuqueIdOrderByNumeroAsc(Long buqueId);

  List<Jornada> findByBuqueIdAndEstadoOrderByNumeroAsc(Long buqueId, EstadoJornada estado);

  Optional<Jornada> findByBuqueIdAndFechaAndFranjaHoraria(Long buqueId, LocalDate fecha, FranjaHoraria franja);

  Optional<Jornada> findByBuqueIdAndNumero(Long buqueId, Integer numero);

  /** Mayor ordinal usado por el buque. 0 si aún no tiene jornadas. */
  @Query("select coalesce(max(j.numero), 0) from Jornada j where j.buque.id = :buqueId")
  int maxNumero(@Param("buqueId") Long buqueId);

  /**
   * Toneladas acumuladas de las jornadas cerradas. Es el descargado según los partes.
   *
   * <p>El estado va como parámetro y no como literal de enum en el JPQL: con
   * {@code @JdbcTypeCode(NAMED_ENUM)} Hibernate castea los literales al nombre del enum
   * Java en minúsculas ({@code estadojornada}), que no es el tipo real de PostgreSQL
   * ({@code estado_jornada}), y la consulta revienta en ejecución.
   */
  @Query("""
      select coalesce(sum(j.realT), 0) from Jornada j
      where j.buque.id = :buqueId and j.estado = :estado
      """)
  double sumRealPorEstado(@Param("buqueId") Long buqueId, @Param("estado") EstadoJornada estado);

  @Query("select count(j) from Jornada j where j.buque.id = :buqueId and j.estado = :estado")
  long contarPorEstado(@Param("buqueId") Long buqueId, @Param("estado") EstadoJornada estado);

  /** Descargado según los partes: suma de las toneladas de las jornadas ya cerradas. */
  default double realAcumulado(Long buqueId) {
    return sumRealPorEstado(buqueId, EstadoJornada.CERRADA);
  }

  default long contarCerradas(Long buqueId) {
    return contarPorEstado(buqueId, EstadoJornada.CERRADA);
  }

  /**
   * Ritmo histórico por material: toneladas reales y manos empleadas en las jornadas
   * ya cerradas, agrupadas por el material del buque. Alimenta al estimador y al
   * recálculo de {@code rendimiento_material}.
   *
   * <p>Se excluyen las jornadas sin manos anotadas: no son muestras válidas de un ritmo
   * que se expresa por mano, y arrastrarían la media hacia abajo sin motivo.
   *
   * @return filas [material (String), sumReal (Number), sumManos (Number), nMuestras (Number),
   *         avgPalas (Number), avgGruas (Number)]
   */
  @Query(nativeQuery = true, value = """
      SELECT b.tipo_carga            AS material,
             SUM(j.real_t)           AS sum_real,
             SUM(j.palas + j.gruas)  AS sum_manos,
             COUNT(*)                AS n_muestras,
             AVG(j.palas)            AS avg_palas,
             AVG(j.gruas)            AS avg_gruas
      FROM jornada j
      JOIN buque b ON b.id = j.buque_id
      WHERE j.estado = 'CERRADA' AND j.real_t > 0 AND b.tipo_carga IS NOT NULL
        AND (j.palas + j.gruas) > 0
      GROUP BY b.tipo_carga
      """)
  List<Object[]> ritmoPorMaterial();

  /**
   * Toneladas descargadas por material, sumando las jornadas cerradas de todos los
   * buques de ese material. Es lo que ha llegado al muelle según los partes.
   *
   * @return filas [material (String), toneladas (Number)]
   */
  @Query(nativeQuery = true, value = """
      SELECT b.tipo_carga AS material, SUM(j.real_t) AS toneladas
      FROM jornada j
      JOIN buque b ON b.id = j.buque_id
      WHERE j.estado = 'CERRADA' AND j.real_t > 0 AND b.tipo_carga IS NOT NULL
      GROUP BY b.tipo_carga
      """)
  List<Object[]> descargadoPorMaterial();
}
