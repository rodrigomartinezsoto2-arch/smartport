package es.psc.smartport.service;

import es.psc.smartport.dto.MuelleMaterialDto;
import es.psc.smartport.dto.SalidasMaterialDto;

import java.time.LocalDate;

/** Agregados del dashboard de operaciones, calculados sobre movimientos reales. */
public interface OperacionesService {

  /** Salidas de material por camión de un día, repartidas por franja. */
  SalidasMaterialDto salidas(LocalDate fecha);

  /** Material que queda en el muelle: lo descargado menos lo que se han llevado. */
  MuelleMaterialDto muelle();
}
