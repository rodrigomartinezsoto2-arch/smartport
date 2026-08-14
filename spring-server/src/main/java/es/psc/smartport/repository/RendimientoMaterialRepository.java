package es.psc.smartport.repository;

import es.psc.smartport.model.RendimientoMaterial;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RendimientoMaterialRepository extends JpaRepository<RendimientoMaterial, Long> {

  /**
   * Búsqueda insensible a mayúsculas: {@code buque.tipo_carga} es texto libre teclado
   * en el alta ("Clinker", "clinker"), así que un match exacto fallaría demasiado a
   * menudo y dejaría objetivos marcados como estimados sin motivo.
   */
  @Query("select r from RendimientoMaterial r where upper(r.material) = upper(:material)")
  Optional<RendimientoMaterial> findByMaterial(@Param("material") String material);

  /** Media de las bases conocidas. Sirve de respaldo para materiales sin histórico. */
  @Query("select avg(r.tJornadaBase) from RendimientoMaterial r")
  Double baseMediaGlobal();
}
