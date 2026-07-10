package es.psc.smartport.model;

/** Tipo enum nativo PostgreSQL `estado_camion`. */
public enum EstadoCamion {
  ENTRANDO,
  EN_CURSO,
  BASCULANDO,
  CARGANDO,
  ESPERANDO_PALA,
  EN_ESPERA,
  FINALIZADO,
  REVISAR
}
