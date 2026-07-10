package es.psc.smartport.repository;

import es.psc.smartport.model.Almacen;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AlmacenRepository extends JpaRepository<Almacen, Long> {

  List<Almacen> findAllByOrderByNombreAsc();

  Optional<Almacen> findFirstByNombreIgnoreCase(String nombre);
}
