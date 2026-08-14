package es.psc.smartport.repository;

import es.psc.smartport.model.Estancia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;

public interface EstanciaRepository extends JpaRepository<Estancia, Long> {

  /** Estancias activas (camión aún dentro de la terminal). */
  List<Estancia> findBySalidaEnIsNullOrderByEntradaEnDesc();

  List<Estancia> findAllByOrderByEntradaEnDesc();

  /**
   * Estancias cerradas en las que el camión SALIÓ más cargado de lo que entró, es decir,
   * se llevó material de la terminal.
   *
   * <p>El signo de la diferencia de pesadas es el que dice la dirección del movimiento y
   * no puede perderse: {@code peso_salida > peso_entrada} es material que se va;
   * al revés es material que llega. Solo lo primero es una salida.
   */
  @Query("""
      select e from Estancia e
      where e.salidaEn is not null
        and e.pesoEntrada is not null and e.pesoSalida is not null
        and e.pesoSalida > e.pesoEntrada
        and e.salidaEn >= :desde
      order by e.salidaEn asc
      """)
  List<Estancia> salidasDesde(@Param("desde") OffsetDateTime desde);

}
